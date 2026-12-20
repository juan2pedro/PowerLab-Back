package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.AssignmentStatus;
import com.jpmt.powerlab.models.domain.PropagationMode;
import com.jpmt.powerlab.models.dto.assignment.AssignmentRequest;
import com.jpmt.powerlab.models.dto.assignment.AssignmentResponse;
import com.jpmt.powerlab.models.dto.assignment.NextWorkoutResponse;

import java.util.List;
import java.util.Optional;

public interface AssignmentService {

    /** Coach: copia su bloque al atleta (copy-on-assign) y crea la asignacion ACTIVE. */
    AssignmentResponse assign(AssignmentRequest request);

    /** Coach: asignaciones que ha hecho, filtrables por atleta y/o estado. */
    List<AssignmentResponse> listForCoach(Long athleteId, AssignmentStatus status);

    /** Atleta: sus asignaciones. */
    List<AssignmentResponse> listForAthlete();

    /** Coach o atleta: cancela una asignacion viva. */
    AssignmentResponse cancel(Long id);

    /** Coach: propaga (in-place) los cambios del bloque maestro a la copia de una asignacion viva. */
    AssignmentResponse propagate(Long assignmentId, PropagationMode mode);

    /** Coach: propaga a TODAS las asignaciones vivas hechas a partir de un bloque maestro suyo. */
    List<AssignmentResponse> propagateFromBlock(Long sourceBlockId, PropagationMode mode);

    /**
     * Siguiente dia no ejecutado del bloque asignado ACTIVE del atleta, en orden
     * {@code (weekNumber, dayIndex)} desde {@code startWeek}. Vacio si no hay bloque activo o ya
     * se completo. {@code requestedAthleteId} null = el propio usuario; si es otro, debe ser su coach.
     */
    Optional<NextWorkoutResponse> nextWorkout(Long requestedAthleteId);

    /**
     * Tras ejecutar un dia: si el bloque ACTIVE del atleta ya no tiene dias pendientes, lo marca
     * COMPLETED. No-op si no hay bloque activo o aun quedan dias.
     */
    void completeActiveAssignmentIfFinished(Long athleteId);
}
