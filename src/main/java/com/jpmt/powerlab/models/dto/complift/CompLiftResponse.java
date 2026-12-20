package com.jpmt.powerlab.models.dto.complift;

import com.jpmt.powerlab.models.domain.MainPattern;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Levantamiento de competición configurado por el atleta para un patrón de movimiento.")
public record CompLiftResponse(
        MainPattern pattern,
        Long exerciseId,
        String exerciseName
) {
}
