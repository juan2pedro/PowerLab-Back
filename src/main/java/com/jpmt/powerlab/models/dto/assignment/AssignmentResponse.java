package com.jpmt.powerlab.models.dto.assignment;

import com.jpmt.powerlab.models.domain.AssignmentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Schema(description = "Asignacion de un bloque a un atleta (copy-on-assign)")
public record AssignmentResponse(
        Long id,
        Long sourceBlockId,
        Long assignedBlockId,
        String blockName,
        Long athleteId,
        String athleteUsername,
        Long assignedById,
        LocalDate startDate,
        Integer startWeek,
        AssignmentStatus status,
        OffsetDateTime createdAt
) {
}
