package com.jpmt.powerlab.models.dto.referencemax;

import com.jpmt.powerlab.models.domain.ReferenceMaxSource;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Schema(description = "RM de referencia (training max) de un ejercicio, con su fecha de vigencia.")
public record ReferenceMaxResponse(
        Long id,
        Long exerciseId,
        String exerciseName,
        Double valueKg,
        LocalDate effectiveFrom,
        ReferenceMaxSource source,
        String note,
        OffsetDateTime createdAt
) {
}
