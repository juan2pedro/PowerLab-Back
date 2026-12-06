package com.jpmt.powerlab.models.dto.referencemax;

import com.jpmt.powerlab.models.domain.ReferenceMaxSource;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Fija el RM de referencia (training max) de un ejercicio a partir de una fecha.")
public record ReferenceMaxRequest(

        @NotNull
        @Positive
        @Schema(description = "Valor del RM de referencia en kg", example = "100.0")
        Double valueKg,

        @Schema(description = "Fecha desde la que es vigente (ISO 8601). Por defecto: hoy. "
                + "Una fecha futura deja el valor anterior vigente hasta entonces (p.ej. inicio del siguiente bloque).",
                example = "2026-12-06")
        LocalDate effectiveFrom,

        @Schema(description = "Origen del valor. Por defecto: MANUAL.", example = "MANUAL")
        ReferenceMaxSource source,

        @Size(max = 255)
        @Schema(description = "Nota opcional", example = "Apertura del bloque de picking")
        String note
) {
}
