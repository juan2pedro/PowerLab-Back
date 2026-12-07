package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.ResourceNotFoundException;
import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.models.dto.metrics.SetFilter;
import com.jpmt.powerlab.models.dto.personalrecord.PersonalRecordDeclareRequest;
import com.jpmt.powerlab.models.dto.personalrecord.PersonalRecordResponse;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxRequest;
import com.jpmt.powerlab.repositories.ExerciseRepository;
import com.jpmt.powerlab.repositories.PersonalRecordRepository;
import com.jpmt.powerlab.repositories.UserRepository;
import com.jpmt.powerlab.repositories.WorkoutSetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class PersonalRecordServiceImpl implements PersonalRecordService {

    private static final LocalDate EPOCH = LocalDate.of(1970, 1, 1);

    private final PersonalRecordRepository repository;
    private final WorkoutSetRepository workoutSetRepository;
    private final ExerciseRepository exerciseRepository;
    private final UserRepository userRepository;
    private final MetricsCalculator metricsCalculator;
    private final ReferenceMaxService referenceMaxService;

    public PersonalRecordServiceImpl(PersonalRecordRepository repository,
                                     WorkoutSetRepository workoutSetRepository,
                                     ExerciseRepository exerciseRepository,
                                     UserRepository userRepository,
                                     MetricsCalculator metricsCalculator,
                                     ReferenceMaxService referenceMaxService) {
        this.repository = repository;
        this.workoutSetRepository = workoutSetRepository;
        this.exerciseRepository = exerciseRepository;
        this.userRepository = userRepository;
        this.metricsCalculator = metricsCalculator;
        this.referenceMaxService = referenceMaxService;
    }

    @Override
    public void evaluate(Long athleteId, Long exerciseId) {
        List<WorkoutSet> sets = workoutSetRepository.findForMetrics(
                EPOCH, LocalDate.now(), List.of(exerciseId), null, SetFilter.WORKING_SETS.setTypes(), athleteId);

        // Mejor serie por e1RM: la equivalencia entre esquemas de reps. Así un 3x95 (e1RM ~104)
        // bate a un 1x100, cosa que el peso crudo no capta.
        WorkoutSet bestSet = null;
        double bestE1rm = 0;
        for (WorkoutSet ws : sets) {
            if (!metricsCalculator.isValidLift(ws)) {
                continue;
            }
            Double e1rm = metricsCalculator.e1rm(ws, ws.getWorkoutEntry().getExercise(), athleteId);
            if (e1rm != null && (bestSet == null || e1rm > bestE1rm)) {
                bestSet = ws;
                bestE1rm = e1rm;
            }
        }
        if (bestSet == null) {
            return;
        }

        // e1RM de la mejor marca ya registrada. Se recalcula desde la serie real de cada PR (nunca se
        // persiste el e1RM); un PR declarado sin serie se toma como un 1RM (valueKg).
        double storedBestE1rm = repository.findByUser_IdAndExercise_IdOrderByDateDescIdDesc(athleteId, exerciseId)
                .stream()
                .mapToDouble(pr -> prE1rm(pr, athleteId))
                .max()
                .orElse(0);
        if (bestE1rm <= storedBestE1rm) {
            return; // no mejora el e1RM vigente
        }

        WorkoutSession session = bestSet.getWorkoutEntry().getSession();
        TrainingSessionTemplate template = session.getTrainingSessionTemplate();
        boolean fromBlock = template != null;

        repository.save(PersonalRecord.builder()
                .user(userRepository.getReferenceById(athleteId))
                .exercise(bestSet.getWorkoutEntry().getExercise())
                .date(session.getDate())
                .weight(bestSet.getWeight())
                .context(fromBlock ? PrContext.TRAINING_BLOCK : PrContext.FREE_TRAINING)
                .contextLabel(fromBlock && template.getBlock() != null ? template.getBlock().getName() : null)
                .sourceSet(bestSet)
                .build());
    }

    /** e1RM de un PR: desde su serie real si existe; si es declarado (sin serie), se asume 1RM = valueKg. */
    private double prE1rm(PersonalRecord pr, Long athleteId) {
        WorkoutSet source = pr.getSourceSet();
        if (source != null) {
            Double e1rm = metricsCalculator.e1rm(source, source.getWorkoutEntry().getExercise(), athleteId);
            if (e1rm != null) {
                return e1rm;
            }
        }
        return pr.getWeight() != null ? pr.getWeight() : 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PersonalRecordResponse> history(Long athleteId, Long exerciseId) {
        List<PersonalRecord> prs = exerciseId != null
                ? repository.findByUser_IdAndExercise_IdOrderByDateDescIdDesc(athleteId, exerciseId)
                : repository.findByUser_IdOrderByDateDescIdDesc(athleteId);
        return prs.stream().map(this::toResponse).toList();
    }

    @Override
    public PersonalRecordResponse declare(Long athleteId, PersonalRecordDeclareRequest request) {
        Exercise exercise = exerciseRepository.findById(request.exerciseId())
                .orElseThrow(() -> new ResourceNotFoundException("Exercise", "id", request.exerciseId()));

        PrContext context = request.context() != null ? request.context() : PrContext.DECLARED;

        PersonalRecord saved = repository.save(PersonalRecord.builder()
                .user(userRepository.getReferenceById(athleteId))
                .exercise(exercise)
                .date(request.achievedOn())
                .weight(request.valueKg())
                .bodyweightKg(request.bodyweightKg())
                .context(context)
                .contextLabel(request.contextLabel())
                .note(request.note())
                .build());

        if (request.bumpReferenceMax()) {
            ReferenceMaxSource src = context == PrContext.COMPETITION
                    ? ReferenceMaxSource.COMPETITION : ReferenceMaxSource.TEST;
            referenceMaxService.set(athleteId, exercise.getId(),
                    new ReferenceMaxRequest(request.valueKg(), request.achievedOn(), src, request.contextLabel()));
        }

        return toResponse(saved);
    }

    private PersonalRecordResponse toResponse(PersonalRecord pr) {
        return new PersonalRecordResponse(
                pr.getId(),
                pr.getExercise().getId(),
                pr.getExercise().getBaseName(),
                pr.getWeight(),
                pr.getSourceSet() != null ? pr.getSourceSet().getReps() : null,
                pr.getDate(),
                pr.getBodyweightKg(),
                pr.getContext(),
                pr.getContextLabel(),
                pr.getNote(),
                pr.getSourceSet() != null ? pr.getSourceSet().getId() : null);
    }
}
