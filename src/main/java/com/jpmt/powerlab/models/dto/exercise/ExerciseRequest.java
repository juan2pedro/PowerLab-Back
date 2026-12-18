package com.jpmt.powerlab.models.dto.exercise;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.validation.VideoUrl;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * DTO para creación/actualización de Exercise
 */
public record ExerciseRequest(
        @Schema(description = "Nombre del ejercicio", example = "Sentadilla con barra")
        @NotBlank(message = "baseName is required")
        String baseName,
        @Schema(description = "Patrón principal del ejercicio", example = "SQUAT")
        @NotNull(message = "mainPattern is required")
        MainPattern mainPattern,
        Implement implement,
        Setup setup,
        Stance stance,
        Grip grip,
        HeightMode heightMode,
        Double heightValue,
        AccommodatingResistance accommodatingResistance,
        Boolean unilateral,
        MeasurementType measurementType,
        LoadMode loadMode,
        String notes,
        @Schema(description = "Enlace al video de tecnica del ejercicio", example = "https://youtu.be/jbuUKTgmUoY")
        @VideoUrl
        String demoVideoUrl
) {
}
