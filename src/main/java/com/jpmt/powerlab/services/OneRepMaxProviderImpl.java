package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.ReferenceMax;
import com.jpmt.powerlab.repositories.ReferenceMaxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/**
 * RM de referencia respaldado por la tabla {@code reference_max} (timeline fechado por atleta y
 * ejercicio). Si el atleta aún no tiene ningún valor fijado para el ejercicio, cae al mapa estático
 * {@code metrics.reference-maxes} (keyeado por exerciseId), que queda <strong>solo como fallback</strong>
 * de arranque y no distingue atleta.
 */
@Service
public class OneRepMaxProviderImpl implements OneRepMaxProvider {

    private final ReferenceMaxRepository repository;
    private final Map<Long, Double> fallbackMaxes;

    public OneRepMaxProviderImpl(
            ReferenceMaxRepository repository,
            @Value("#{${metrics.reference-maxes:{}}}") Map<Long, Double> fallbackMaxes) {
        this.repository = repository;
        this.fallbackMaxes = fallbackMaxes;
    }

    @Override
    public Optional<Double> referenceMax(Long athleteId, Long exerciseId, LocalDate asOf) {
        LocalDate resolvedAsOf = asOf != null ? asOf : LocalDate.now();
        return repository
                .findTopByUser_IdAndExercise_IdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
                        athleteId, exerciseId, resolvedAsOf)
                .map(ReferenceMax::getValueKg)
                .or(() -> Optional.ofNullable(fallbackMaxes.get(exerciseId)));
    }
}