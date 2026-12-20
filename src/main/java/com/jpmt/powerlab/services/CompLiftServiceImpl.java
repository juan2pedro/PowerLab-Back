package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.ResourceNotFoundException;
import com.jpmt.powerlab.models.domain.Exercise;
import com.jpmt.powerlab.models.domain.MainPattern;
import com.jpmt.powerlab.models.domain.User;
import com.jpmt.powerlab.models.domain.UserCompLift;
import com.jpmt.powerlab.models.dto.complift.CompLiftRequest;
import com.jpmt.powerlab.models.dto.complift.CompLiftResponse;
import com.jpmt.powerlab.repositories.ExerciseRepository;
import com.jpmt.powerlab.repositories.UserCompLiftRepository;
import com.jpmt.powerlab.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CompLiftServiceImpl implements CompLiftService {

    private final UserCompLiftRepository userCompLiftRepository;
    private final UserRepository userRepository;
    private final ExerciseRepository exerciseRepository;

    public CompLiftServiceImpl(UserCompLiftRepository userCompLiftRepository,
                               UserRepository userRepository,
                               ExerciseRepository exerciseRepository) {
        this.userCompLiftRepository = userCompLiftRepository;
        this.userRepository = userRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompLiftResponse> getAll(Long athleteId) {
        return userCompLiftRepository.findByUser_Id(athleteId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public CompLiftResponse set(Long athleteId, MainPattern pattern, CompLiftRequest request) {
        User user = userRepository.findById(athleteId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + athleteId));
        Exercise exercise = exerciseRepository.findById(request.exerciseId())
                .orElseThrow(() -> new ResourceNotFoundException("Ejercicio no encontrado: " + request.exerciseId()));

        UserCompLift ucl = userCompLiftRepository.findByUser_IdAndPattern(athleteId, pattern)
                .orElseGet(() -> UserCompLift.builder().user(user).pattern(pattern).build());
        ucl.setExercise(exercise);

        return toResponse(userCompLiftRepository.save(ucl));
    }

    @Override
    public void delete(Long athleteId, MainPattern pattern) {
        userCompLiftRepository.findByUser_IdAndPattern(athleteId, pattern)
                .ifPresent(userCompLiftRepository::delete);
    }

    private CompLiftResponse toResponse(UserCompLift ucl) {
        return new CompLiftResponse(ucl.getPattern(), ucl.getExercise().getId(), ucl.getExercise().getBaseName());
    }
}
