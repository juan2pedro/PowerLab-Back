package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.dto.personalrecord.PersonalRecordDeclareRequest;
import com.jpmt.powerlab.models.dto.personalrecord.PersonalRecordResponse;

import java.util.List;

public interface PersonalRecordService {

    /**
     * Reevalúa las marcas reales del atleta en un ejercicio tras loguear/editar series: si la serie
     * válida más pesada supera la mejor marca materializada, inserta un {@code PersonalRecord} nuevo.
     * Idempotente: si no se ha batido nada, no hace nada.
     */
    void evaluate(Long athleteId, Long exerciseId);

    /** Histórico materializado del atleta (opcionalmente filtrado por ejercicio). */
    List<PersonalRecordResponse> history(Long athleteId, Long exerciseId);

    /** Registra un PR declarado o de competición (sin serie de origen). */
    PersonalRecordResponse declare(Long athleteId, PersonalRecordDeclareRequest request);
}
