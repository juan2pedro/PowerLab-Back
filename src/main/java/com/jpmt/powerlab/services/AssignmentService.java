package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.AssignmentStatus;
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

    /**
     * Siguiente dia no ejecutado del bloque asignado ACTIVE del atleta, en orden
     * {@code (weekNumber, dayIndex)} desde {@code startWeek}. Vacio si no hay bloque activo o ya
     * se completo. {@code requestedAthleteId} null = el propio usuario; si es otro, debe ser su coach.
     */
    Optional<NextWorkoutResponse> nextWorkout(Long requestedAthleteId);
}
