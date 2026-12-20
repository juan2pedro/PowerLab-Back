package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.BadRequestException;
import com.jpmt.powerlab.exceptions.ResourceNotFoundException;
import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.models.dto.assignment.AssignmentRequest;
import com.jpmt.powerlab.models.dto.assignment.AssignmentResponse;
import com.jpmt.powerlab.models.dto.assignment.NextWorkoutResponse;
import com.jpmt.powerlab.repositories.*;
import com.jpmt.powerlab.security.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class AssignmentServiceImpl implements AssignmentService {

    private static final List<AssignmentStatus> LIVE_STATUSES =
            List.of(AssignmentStatus.ASSIGNED, AssignmentStatus.ACTIVE);

    private final BlockAssignmentRepository assignmentRepository;
    private final BlockRepository blockRepository;
    private final UserRepository userRepository;
    private final TrainingSessionTemplateRepository sessionTemplateRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final BlockCopier blockCopier;
    private final BlockPropagator blockPropagator;
    private final AuthorizationService authorizationService;
    private final CurrentUserProvider currentUserProvider;

    public AssignmentServiceImpl(BlockAssignmentRepository assignmentRepository,
                                 BlockRepository blockRepository,
                                 UserRepository userRepository,
                                 TrainingSessionTemplateRepository sessionTemplateRepository,
                                 WorkoutSessionRepository workoutSessionRepository,
                                 BlockCopier blockCopier,
                                 BlockPropagator blockPropagator,
                                 AuthorizationService authorizationService,
                                 CurrentUserProvider currentUserProvider) {
        this.assignmentRepository = assignmentRepository;
        this.blockRepository = blockRepository;
        this.userRepository = userRepository;
        this.sessionTemplateRepository = sessionTemplateRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.blockCopier = blockCopier;
        this.blockPropagator = blockPropagator;
        this.authorizationService = authorizationService;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public AssignmentResponse assign(AssignmentRequest request) {
        User coach = currentUserProvider.currentUser();

        // El bloque debe ser del coach; si no, 404 (no revelar bloques ajenos).
        Block source = blockRepository.findByIdAndOwner_Id(request.sourceBlockId(), coach.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", request.sourceBlockId()));

        // El coach debe tener relacion ACTIVE con el atleta.
        authorizationService.assertActiveCoachOf(request.athleteId());

        // MVP: un solo bloque vivo por atleta.
        if (assignmentRepository.existsByAthlete_IdAndStatusIn(request.athleteId(), LIVE_STATUSES)) {
            throw new BadRequestException("El atleta ya tiene un bloque asignado activo.");
        }

        User athlete = userRepository.findById(request.athleteId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.athleteId()));

        Block assignedBlock = blockCopier.deepCopy(source, athlete);

        OffsetDateTime now = OffsetDateTime.now();
        BlockAssignment assignment = BlockAssignment.builder()
                .sourceBlock(source)
                .assignedBlock(assignedBlock)
                .athlete(athlete)
                .assignedBy(coach)
                .startDate(request.startDate())
                .startWeek(request.startWeek() != null ? request.startWeek() : 1)
                .status(AssignmentStatus.ACTIVE)
                .lastPropagatedAt(now)
                .build();

        return toResponse(assignmentRepository.save(assignment));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentResponse> listForCoach(Long athleteId, AssignmentStatus status) {
        Long coachId = currentUserProvider.currentUserId();
        return assignmentRepository.findByAssignedBy_Id(coachId).stream()
                .filter(a -> athleteId == null || a.getAthlete().getId().equals(athleteId))
                .filter(a -> status == null || a.getStatus() == status)
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentResponse> listForAthlete() {
        return assignmentRepository.findByAthlete_Id(currentUserProvider.currentUserId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public AssignmentResponse cancel(Long id) {
        Long userId = currentUserProvider.currentUserId();
        BlockAssignment assignment = assignmentRepository.findById(id)
                .filter(a -> a.getAssignedBy().getId().equals(userId) || a.getAthlete().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("BlockAssignment", "id", id));
        if (assignment.getStatus() == AssignmentStatus.CANCELLED
                || assignment.getStatus() == AssignmentStatus.COMPLETED) {
            throw new BadRequestException("La asignacion ya esta finalizada.");
        }
        assignment.setStatus(AssignmentStatus.CANCELLED);
        return toResponse(assignmentRepository.save(assignment));
    }

    @Override
    public AssignmentResponse propagate(Long assignmentId, PropagationMode mode) {
        Long coachId = currentUserProvider.currentUserId();
        BlockAssignment assignment = assignmentRepository.findByIdAndAssignedBy_Id(assignmentId, coachId)
                .orElseThrow(() -> new ResourceNotFoundException("BlockAssignment", "id", assignmentId));
        if (!LIVE_STATUSES.contains(assignment.getStatus())) {
            throw new BadRequestException("Solo se puede propagar a una asignacion viva.");
        }
        blockPropagator.propagate(assignment.getSourceBlock(), assignment.getAssignedBlock(),
                assignment.getAthlete().getId(), mode);
        assignment.setLastPropagatedAt(OffsetDateTime.now());
        return toResponse(assignmentRepository.save(assignment));
    }

    @Override
    public List<AssignmentResponse> propagateFromBlock(Long sourceBlockId, PropagationMode mode) {
        Long coachId = currentUserProvider.currentUserId();
        // El bloque maestro debe ser del coach; si no, 404 (no revelar bloques ajenos).
        Block source = blockRepository.findByIdAndOwner_Id(sourceBlockId, coachId)
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", sourceBlockId));

        List<BlockAssignment> live = assignmentRepository.findByAssignedBy_Id(coachId).stream()
                .filter(a -> a.getSourceBlock().getId().equals(sourceBlockId))
                .filter(a -> LIVE_STATUSES.contains(a.getStatus()))
                .toList();

        OffsetDateTime now = OffsetDateTime.now();
        for (BlockAssignment assignment : live) {
            blockPropagator.propagate(source, assignment.getAssignedBlock(),
                    assignment.getAthlete().getId(), mode);
            assignment.setLastPropagatedAt(now);
        }
        assignmentRepository.saveAll(live);
        return live.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NextWorkoutResponse> nextWorkout(Long requestedAthleteId) {
        Long athleteId = authorizationService.resolveReadableAthlete(requestedAthleteId);

        return assignmentRepository.findByAthlete_IdAndStatus(athleteId, AssignmentStatus.ACTIVE)
                .flatMap(assignment -> firstPendingDay(assignment)
                        .map(d -> new NextWorkoutResponse(
                                assignment.getId(),
                                assignment.getAssignedBlock().getId(),
                                d.getWeekNumber(),
                                d.getDayIndex(),
                                d.getId(),
                                d.getConjugatedDayType(),
                                d.getNotes())));
    }

    @Override
    public void completeActiveAssignmentIfFinished(Long athleteId) {
        assignmentRepository.findByAthlete_IdAndStatus(athleteId, AssignmentStatus.ACTIVE)
                .filter(a -> firstPendingDay(a).isEmpty())
                .ifPresent(a -> {
                    a.setStatus(AssignmentStatus.COMPLETED);
                    assignmentRepository.save(a);
                });
    }

    /** Primer dia (orden week, dayIndex, desde startWeek) de la copia que el atleta aun no ejecuto. */
    private Optional<TrainingSessionTemplate> firstPendingDay(BlockAssignment assignment) {
        int startWeek = assignment.getStartWeek() != null ? assignment.getStartWeek() : 1;

        List<TrainingSessionTemplate> days = sessionTemplateRepository
                .findByBlock_IdOrderByWeekNumberAscDayIndexAsc(assignment.getAssignedBlock().getId()).stream()
                .filter(d -> d.getWeekNumber() >= startWeek)
                .toList();
        if (days.isEmpty()) {
            return Optional.empty();
        }

        List<Long> templateIds = days.stream().map(TrainingSessionTemplate::getId).toList();
        Set<Long> executed = new HashSet<>(
                workoutSessionRepository.findExecutedTemplateIds(assignment.getAthlete().getId(), templateIds));

        return days.stream().filter(d -> !executed.contains(d.getId())).findFirst();
    }

    private AssignmentResponse toResponse(BlockAssignment a) {
        OffsetDateTime contentUpdatedAt = a.getSourceBlock().getContentUpdatedAt();
        boolean hasPendingChanges = LIVE_STATUSES.contains(a.getStatus())
                && contentUpdatedAt != null && a.getLastPropagatedAt() != null
                && contentUpdatedAt.isAfter(a.getLastPropagatedAt());
        return new AssignmentResponse(
                a.getId(),
                a.getSourceBlock().getId(),
                a.getAssignedBlock().getId(),
                a.getAssignedBlock().getName(),
                a.getAthlete().getId(),
                a.getAthlete().getUsername(),
                a.getAssignedBy().getId(),
                a.getStartDate(),
                a.getStartWeek(),
                a.getStatus(),
                a.getCreatedAt(),
                a.getLastPropagatedAt(),
                hasPendingChanges
        );
    }
}
