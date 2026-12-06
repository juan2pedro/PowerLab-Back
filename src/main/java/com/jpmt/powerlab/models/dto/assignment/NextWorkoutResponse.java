package com.jpmt.powerlab.models.dto.assignment;

import com.jpmt.powerlab.models.domain.ConjugatedDayType;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Siguiente dia no ejecutado del bloque asignado activo del atleta")
public record NextWorkoutResponse(
        Long assignmentId,
        Long blockId,
        Integer weekNumber,
        Integer dayIndex,
        Long templateId,
        ConjugatedDayType conjugatedDayType,
        String notes
) {
}
