package com.jpmt.powerlab.models.dto.complift;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Ejercicio a configurar como levantamiento de competición para un patrón.")
public record CompLiftRequest(
        @NotNull(message = "El exerciseId es obligatorio")
        @Schema(description = "ID del ejercicio que será el comp lift para el patrón indicado")
        Long exerciseId
) {
}
