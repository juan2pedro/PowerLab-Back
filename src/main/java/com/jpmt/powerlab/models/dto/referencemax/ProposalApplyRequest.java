package com.jpmt.powerlab.models.dto.referencemax;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

@Schema(description = "Aplica una propuesta: crea el RM de referencia. Campos opcionales para ajustar valor y fecha.")
public record ProposalApplyRequest(

        @Positive
        @Schema(description = "Valor a fijar. Por defecto: el sugerido por la propuesta.", example = "102.5")
        Double valueKg,

        @Schema(description = "Fecha de vigencia. Por defecto: hoy. Fecha futura = 'aplicar en el siguiente bloque'.",
                example = "2027-01-07")
        LocalDate effectiveFrom
) {
}
