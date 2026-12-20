package com.jpmt.powerlab.models.dto.block;

import com.jpmt.powerlab.models.domain.AssignmentStatus;

/** Datos de la asignacion de la que proviene un bloque copia (null si el bloque es propio). */
public record BlockAssignmentInfo(
        Long id,
        String coachUsername,
        AssignmentStatus status
) {
}
