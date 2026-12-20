package com.jpmt.powerlab.models.dto.block;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de POST /api/blocks/{blockId}/weeks/{week}/copy. */
public record CopyWeekRequest(
        @Schema(description = "Semana destino (>= 1).", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Min(1)
        Integer targetWeek,

        @Schema(description = "Si la semana destino ya tiene sesiones: true la sustituye, false da 409.")
        boolean replace
) {
}
