package com.jpmt.powerlab.models.dto.referencemax;

import com.jpmt.powerlab.models.domain.ProposalStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Propuesta de subida del RM de referencia, pendiente de resolver por el coach.")
public record ReferenceMaxProposalResponse(
        Long id,
        Long exerciseId,
        String exerciseName,
        Double currentReferenceKg,
        Double suggestedKg,
        Long sourceSetId,
        LocalDate detectedOn,
        ProposalStatus status
) {
}
