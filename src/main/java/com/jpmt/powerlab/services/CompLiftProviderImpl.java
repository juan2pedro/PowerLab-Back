package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.MainPattern;
import com.jpmt.powerlab.repositories.UserCompLiftRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Service
public class CompLiftProviderImpl implements CompLiftProvider {

    private final UserCompLiftRepository userCompLiftRepository;
    private final Map<String, Long> globalFallback;

    public CompLiftProviderImpl(UserCompLiftRepository userCompLiftRepository,
                                @Value("#{${metrics.comp-lifts:{}}}") Map<String, Long> globalFallback) {
        this.userCompLiftRepository = userCompLiftRepository;
        this.globalFallback = globalFallback;
    }

    @Override
    public Optional<Long> compLiftExerciseId(Long athleteId, MainPattern lift) {
        return userCompLiftRepository.findByUser_IdAndPattern(athleteId, lift)
                .map(ucl -> ucl.getExercise().getId())
                .or(() -> Optional.ofNullable(globalFallback.get(lift.name())));
    }
}
