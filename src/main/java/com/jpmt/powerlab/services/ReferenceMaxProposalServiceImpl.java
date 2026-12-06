package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.BadRequestException;
import com.jpmt.powerlab.exceptions.ResourceNotFoundException;
import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.models.dto.metrics.SetFilter;
import com.jpmt.powerlab.models.dto.referencemax.ProposalApplyRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxProposalResponse;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxResponse;
import com.jpmt.powerlab.repositories.ReferenceMaxProposalRepository;
import com.jpmt.powerlab.repositories.ReferenceMaxRepository;
import com.jpmt.powerlab.repositories.WorkoutSetRepository;
import com.jpmt.powerlab.security.CurrentUserProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ReferenceMaxProposalServiceImpl implements ReferenceMaxProposalService {

    private static final LocalDate EPOCH = LocalDate.of(1970, 1, 1);

    private final ReferenceMaxProposalRepository repository;
    private final ReferenceMaxRepository referenceMaxRepository;
    private final WorkoutSetRepository workoutSetRepository;
    private final MetricsCalculator metricsCalculator;
    private final OneRepMaxProvider oneRepMaxProvider;
    private final ReferenceMaxService referenceMaxService;
    private final CurrentUserProvider currentUserProvider;

    /** Margen mínimo (kg) que el e1RM debe superar al RM vigente para proponer subida. */
    private final double thresholdKg;

    public ReferenceMaxProposalServiceImpl(ReferenceMaxProposalRepository repository,
                                           ReferenceMaxRepository referenceMaxRepository,
                                           WorkoutSetRepository workoutSetRepository,
                                           MetricsCalculator metricsCalculator,
                                           OneRepMaxProvider oneRepMaxProvider,
                                           ReferenceMaxService referenceMaxService,
                                           CurrentUserProvider currentUserProvider,
                                           @Value("${reference-max.proposal-threshold-kg:2.5}") double thresholdKg) {
        this.repository = repository;
        this.referenceMaxRepository = referenceMaxRepository;
        this.workoutSetRepository = workoutSetRepository;
        this.metricsCalculator = metricsCalculator;
        this.oneRepMaxProvider = oneRepMaxProvider;
        this.referenceMaxService = referenceMaxService;
        this.currentUserProvider = currentUserProvider;
        this.thresholdKg = thresholdKg;
    }

    @Override
    public void evaluate(Long athleteId, Long exerciseId) {
        LocalDate today = LocalDate.now();

        List<WorkoutSet> sets = workoutSetRepository.findForMetrics(
                EPOCH, today, List.of(exerciseId), null, SetFilter.WORKING_SETS.setTypes(), athleteId);

        Double bestE1rm = null;
        WorkoutSet bestSet = null;
        for (WorkoutSet ws : sets) {
            Exercise exercise = ws.getWorkoutEntry().getExercise();
            Double e1rm = metricsCalculator.e1rm(ws, exercise, athleteId);
            if (e1rm != null && (bestE1rm == null || e1rm > bestE1rm)) {
                bestE1rm = e1rm;
                bestSet = ws;
            }
        }
        if (bestSet == null) {
            return;
        }

        // Sin RM vigente no se propone: el inicial lo fija el coach a mano (apertura del bloque).
        Optional<Double> vigente = oneRepMaxProvider.referenceMax(athleteId, exerciseId, today);
        if (vigente.isEmpty() || bestE1rm <= vigente.get() + thresholdKg) {
            return;
        }

        double suggested = round1(bestE1rm);
        Optional<ReferenceMaxProposal> existing =
                repository.findByUser_IdAndExercise_IdAndStatus(athleteId, exerciseId, ProposalStatus.PENDING);

        if (existing.isPresent()) {
            ReferenceMaxProposal proposal = existing.get();
            if (proposal.getSuggestedKg() >= suggested) {
                return; // ya hay una pendiente igual o más alta
            }
            proposal.setSuggestedKg(suggested);
            proposal.setCurrentReferenceKg(vigente.get());
            proposal.setSourceSet(bestSet);
            proposal.setDetectedOn(today);
            repository.save(proposal);
            return;
        }

        repository.save(ReferenceMaxProposal.builder()
                .user(bestSet.getWorkoutEntry().getSession().getOwner())
                .exercise(bestSet.getWorkoutEntry().getExercise())
                .currentReferenceKg(vigente.get())
                .suggestedKg(suggested)
                .sourceSet(bestSet)
                .detectedOn(today)
                .status(ProposalStatus.PENDING)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReferenceMaxProposalResponse> pending(Long athleteId) {
        return repository.findByUser_IdAndStatusOrderByDetectedOnDescIdDesc(athleteId, ProposalStatus.PENDING)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public ReferenceMaxProposalResponse apply(Long proposalId, Long athleteId, ProposalApplyRequest request) {
        ReferenceMaxProposal proposal = loadPending(proposalId, athleteId);

        double value = request != null && request.valueKg() != null ? request.valueKg() : proposal.getSuggestedKg();
        LocalDate effectiveFrom = request != null && request.effectiveFrom() != null
                ? request.effectiveFrom() : LocalDate.now();

        ReferenceMaxResponse created = referenceMaxService.set(athleteId, proposal.getExercise().getId(),
                new ReferenceMaxRequest(value, effectiveFrom, ReferenceMaxSource.PROPOSAL, null));

        proposal.setStatus(ProposalStatus.APPLIED);
        proposal.setResolvedBy(currentUserProvider.currentUser());
        proposal.setResolvedAt(OffsetDateTime.now());
        proposal.setAppliedReference(referenceMaxRepository.getReferenceById(created.id()));
        return toResponse(repository.save(proposal));
    }

    @Override
    public ReferenceMaxProposalResponse dismiss(Long proposalId, Long athleteId) {
        ReferenceMaxProposal proposal = loadPending(proposalId, athleteId);
        proposal.setStatus(ProposalStatus.DISMISSED);
        proposal.setResolvedBy(currentUserProvider.currentUser());
        proposal.setResolvedAt(OffsetDateTime.now());
        return toResponse(repository.save(proposal));
    }

    private ReferenceMaxProposal loadPending(Long proposalId, Long athleteId) {
        ReferenceMaxProposal proposal = repository.findByIdAndUser_Id(proposalId, athleteId)
                .orElseThrow(() -> new ResourceNotFoundException("ReferenceMaxProposal", "id", proposalId));
        if (proposal.getStatus() != ProposalStatus.PENDING) {
            throw new BadRequestException("La propuesta " + proposalId + " ya está resuelta.");
        }
        return proposal;
    }

    private ReferenceMaxProposalResponse toResponse(ReferenceMaxProposal p) {
        return new ReferenceMaxProposalResponse(
                p.getId(),
                p.getExercise().getId(),
                p.getExercise().getBaseName(),
                p.getCurrentReferenceKg(),
                p.getSuggestedKg(),
                p.getSourceSet().getId(),
                p.getDetectedOn(),
                p.getStatus());
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
