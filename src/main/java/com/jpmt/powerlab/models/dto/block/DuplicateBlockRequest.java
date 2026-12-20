package com.jpmt.powerlab.models.dto.block;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/** Cuerpo opcional de POST /api/blocks/{id}/duplicate. */
public record DuplicateBlockRequest(
        @Schema(description = "Nombre del nuevo bloque. Por defecto: \"<nombre> (copia)\".")
        @Size(max = 100)
        String name
) {
}
