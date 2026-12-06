package com.jpmt.powerlab.models.dto.assignment;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Schema(description = "Peticion del coach para asignar un bloque de su biblioteca a un atleta")
public record AssignmentRequest(
        @NotNull
        @Schema(description = "Id del bloque de la biblioteca del coach a asignar", example = "12")
        Long sourceBlockId,

        @NotNull
        @Schema(description = "Id del atleta destino (relacion ACTIVE con el coach)", example = "9")
        Long athleteId,

        @Schema(description = "Fecha de arranque del bloque para el atleta", example = "2026-01-06")
        LocalDate startDate,

        @Min(1)
        @Schema(description = "Semana del bloque por la que arranca el atleta (relativa a la plantilla). Por defecto 1", example = "1")
        Integer startWeek
) {
}
