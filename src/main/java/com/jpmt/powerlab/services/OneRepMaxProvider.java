package com.jpmt.powerlab.services;

import java.time.LocalDate;
import java.util.Optional;

public interface OneRepMaxProvider {

    /**
     * RM de referencia (training max) del atleta para el ejercicio, vigente a la fecha {@code asOf}
     * (carry-forward: el último valor fijado con fecha efectiva &lt;= {@code asOf}).
     */
    Optional<Double> referenceMax(Long athleteId, Long exerciseId, LocalDate asOf);

    /** Atajo: RM vigente hoy. */
    default Optional<Double> referenceMax(Long athleteId, Long exerciseId) {
        return referenceMax(athleteId, exerciseId, LocalDate.now());
    }
}
