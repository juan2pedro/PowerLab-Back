package com.jpmt.powerlab.models.dto.block;

import com.jpmt.powerlab.models.domain.BlockOrigin;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

public record BlockResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String name,
        String notes,
        OffsetDateTime createdAt,

        @Schema(description = "Null = activo; con fecha = archivado.")
        OffsetDateTime archivedAt,

        @Schema(description = "OWN (propio) o ASSIGNED (copia recibida de un coach).",
                requiredMode = Schema.RequiredMode.REQUIRED)
        BlockOrigin origin,

        @Schema(description = "Datos de la asignacion si origin=ASSIGNED; null si es propio.")
        BlockAssignmentInfo assignment
) {

}
