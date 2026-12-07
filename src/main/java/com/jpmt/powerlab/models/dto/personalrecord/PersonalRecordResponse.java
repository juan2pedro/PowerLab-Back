package com.jpmt.powerlab.models.dto.personalrecord;

import com.jpmt.powerlab.models.domain.PrContext;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Récord personal real materializado (peso efectivamente levantado).")
public record PersonalRecordResponse(
        Long id,
        Long exerciseId,
        String exerciseName,
        Double valueKg,
        Integer reps,
        LocalDate achievedOn,
        Double bodyweightKg,
        PrContext context,
        String contextLabel,
        String note,
        Long sourceSetId
) {
}
