package com.jpmt.powerlab.models.dto.personalrecord;

import com.jpmt.powerlab.models.domain.PrContext;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "PR declarado o de competición (no proviene de una serie logueada).")
public record PersonalRecordDeclareRequest(

        @NotNull
        @Schema(description = "Ejercicio del PR", example = "1")
        Long exerciseId,

        @NotNull
        @Positive
        @Schema(description = "Peso real levantado en kg", example = "102.5")
        Double valueKg,

        @NotNull
        @Schema(description = "Fecha en que se consiguió (ISO 8601)", example = "2026-12-01")
        LocalDate achievedOn,

        @Schema(description = "Contexto. Por defecto: DECLARED.", example = "COMPETITION")
        PrContext context,

        @Size(max = 255)
        @Schema(description = "Etiqueta congelada del contexto", example = "Nacional 2026")
        String contextLabel,

        @Positive
        @Schema(description = "Peso corporal en ese momento (opcional)", example = "82.5")
        Double bodyweightKg,

        @Size(max = 255)
        @Schema(description = "Nota opcional")
        String note,

        @Schema(description = "Si true, fija además este valor como RM de referencia (training max) desde achievedOn. "
                + "Útil para que una competición o toma de marcas actualice los % directamente.", example = "true")
        boolean bumpReferenceMax
) {
}
