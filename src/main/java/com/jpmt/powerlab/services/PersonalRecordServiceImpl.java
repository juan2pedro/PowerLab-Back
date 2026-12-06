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
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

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

        Optional<WorkoutSet> heaviest = sets.stream()
                .filter(metricsCalculator::isValidLift)
                .max(Comparator.comparingDouble(WorkoutSet::getWeight)
                        .thenComparingInt(ws -> ws.getReps() == null ? 0 : ws.getReps()));
        if (heaviest.isEmpty()) {
            return;
        }

        double best = heaviest.get().getWeight();
        Double storedBest = repository.findTopByUser_IdAndExercise_IdOrderByWeightDesc(athleteId, exerciseId)
                .map(PersonalRecord::getWeight)
                .orElse(null);
        if (storedBest != null && storedBest >= best) {
            return; // nada que batir
        }

        WorkoutSet ws = heaviest.get();
        WorkoutSession session = ws.getWorkoutEntry().getSession();
        TrainingSessionTemplate template = session.getTrainingSessionTemplate();
        boolean fromBlock = template != null;

        repository.save(PersonalRecord.builder()
                .user(userRepository.getReferenceById(athleteId))
                .exercise(ws.getWorkoutEntry().getExercise())
                .date(session.getDate())
                .weight(best)
                .context(fromBlock ? PrContext.TRAINING_BLOCK : PrContext.FREE_TRAINING)
                .contextLabel(fromBlock && template.getBlock() != null ? template.getBlock().getName() : null)
                .sourceSet(ws)
                .build());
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
                pr.getDate(),
                pr.getBodyweightKg(),
                pr.getContext(),
                pr.getContextLabel(),
                pr.getNote(),
                pr.getSourceSet() != null ? pr.getSourceSet().getId() : null);
    }
}
