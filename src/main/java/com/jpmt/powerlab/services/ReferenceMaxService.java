package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxResponse;

import java.time.LocalDate;
import java.util.List;

public interface ReferenceMaxService {

    /** RM vigentes de cada ejercicio del atleta a la fecha dada (carry-forward). */
    List<ReferenceMaxResponse> current(Long athleteId, LocalDate asOf);

    /** Histórico del RM de un ejercicio del atleta, más reciente primero. */
    List<ReferenceMaxResponse> history(Long athleteId, Long exerciseId);

    /** Fija (inserta una fila nueva en el timeline) el RM de referencia de un ejercicio. */
    ReferenceMaxResponse set(Long athleteId, Long exerciseId, ReferenceMaxRequest request);
}
