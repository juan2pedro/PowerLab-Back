package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.dto.referencemax.ProposalApplyRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxProposalResponse;

import java.util.List;

public interface ReferenceMaxProposalService {

    /**
     * Tras loguear/editar series, comprueba si el mejor e1RM del ejercicio supera el RM vigente por
     * encima del umbral y, si es así, crea (o supersede) la propuesta PENDING. No toca el RM.
     */
    void evaluate(Long athleteId, Long exerciseId);

    /** Propuestas pendientes del atleta (bandeja del coach). */
    List<ReferenceMaxProposalResponse> pending(Long athleteId);

    /** Aplica la propuesta: crea el RM de referencia (valor/fecha ajustables) y la marca APPLIED. */
    ReferenceMaxProposalResponse apply(Long proposalId, Long athleteId, ProposalApplyRequest request);

    /** Ignora la propuesta: la marca DISMISSED sin tocar el RM. */
    ReferenceMaxProposalResponse dismiss(Long proposalId, Long athleteId);
}
