package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.ResourceNotFoundException;
import com.jpmt.powerlab.models.domain.Exercise;
import com.jpmt.powerlab.models.domain.ReferenceMax;
import com.jpmt.powerlab.models.domain.ReferenceMaxSource;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxResponse;
import com.jpmt.powerlab.repositories.ExerciseRepository;
import com.jpmt.powerlab.repositories.ReferenceMaxRepository;
import com.jpmt.powerlab.repositories.UserRepository;
import com.jpmt.powerlab.security.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ReferenceMaxServiceImpl implements ReferenceMaxService {

    private final ReferenceMaxRepository repository;
    private final ExerciseRepository exerciseRepository;
    private final UserRepository userRepository;
    private final CurrentUserProvider currentUserProvider;

    public ReferenceMaxServiceImpl(ReferenceMaxRepository repository,
                                   ExerciseRepository exerciseRepository,
                                   UserRepository userRepository,
                                   CurrentUserProvider currentUserProvider) {
        this.repository = repository;
        this.exerciseRepository = exerciseRepository;
        this.userRepository = userRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReferenceMaxResponse> current(Long athleteId, LocalDate asOf) {
        LocalDate resolvedAsOf = asOf != null ? asOf : LocalDate.now();
        // El histórico viene ordenado por ejercicio y, dentro, por fecha desc: la primera fila de cada
        // ejercicio cuya fecha efectiva <= asOf es la vigente.
        Map<Long, ReferenceMaxResponse> currentByExercise = new LinkedHashMap<>();
        for (ReferenceMax rm : repository.findByUser_IdOrderByExercise_IdAscEffectiveFromDescIdDesc(athleteId)) {
            if (!rm.getEffectiveFrom().isAfter(resolvedAsOf)) {
                currentByExercise.putIfAbsent(rm.getExercise().getId(), toResponse(rm));
            }
        }
        return List.copyOf(currentByExercise.values());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReferenceMaxResponse> history(Long athleteId, Long exerciseId) {
        return repository.findByUser_IdAndExercise_IdOrderByEffectiveFromDescIdDesc(athleteId, exerciseId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public ReferenceMaxResponse set(Long athleteId, Long exerciseId, ReferenceMaxRequest request) {
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise", "id", exerciseId));

        ReferenceMax entity = ReferenceMax.builder()
                .user(userRepository.getReferenceById(athleteId))
                .exercise(exercise)
                .valueKg(request.valueKg())
                .effectiveFrom(request.effectiveFrom() != null ? request.effectiveFrom() : LocalDate.now())
                .source(request.source() != null ? request.source() : ReferenceMaxSource.MANUAL)
                .note(request.note())
                .createdBy(currentUserProvider.currentUser())
                .build();

        return toResponse(repository.save(entity));
    }

    private ReferenceMaxResponse toResponse(ReferenceMax rm) {
        return new ReferenceMaxResponse(
                rm.getId(),
                rm.getExercise().getId(),
                rm.getExercise().getBaseName(),
                rm.getValueKg(),
                rm.getEffectiveFrom(),
                rm.getSource(),
                rm.getNote(),
                rm.getCreatedAt());
    }
}
