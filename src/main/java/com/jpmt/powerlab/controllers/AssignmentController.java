package com.jpmt.powerlab.controllers;

import com.jpmt.powerlab.models.domain.AssignmentStatus;
import com.jpmt.powerlab.models.domain.PropagationMode;
import com.jpmt.powerlab.models.dto.assignment.AssignmentRequest;
import com.jpmt.powerlab.models.dto.assignment.AssignmentResponse;
import com.jpmt.powerlab.services.AssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assignments")
@Tag(name = "Assignments", description = "Asignacion de bloques coach -> atleta (copy-on-assign).")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('COACH')")
    @Operation(summary = "Asignar un bloque a un atleta (coach)",
            description = "Copia en profundidad el bloque del coach a una instancia nueva propiedad del atleta y crea la asignacion ACTIVE.")
    public ResponseEntity<AssignmentResponse> assign(@RequestBody @Valid AssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.assign(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('COACH')")
    @Operation(summary = "Listar mis asignaciones (coach)",
            description = "Las asignaciones hechas por el coach actual, filtrables por atleta y/o estado.")
    public List<AssignmentResponse> listForCoach(
            @RequestParam(required = false) Long athleteId,
            @RequestParam(required = false) AssignmentStatus status) {
        return assignmentService.listForCoach(athleteId, status);
    }

    @GetMapping("/mine")
    @Operation(summary = "Mis asignaciones (atleta)", description = "Las asignaciones recibidas por el usuario actual.")
    public List<AssignmentResponse> listForAthlete() {
        return assignmentService.listForAthlete();
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancelar una asignacion (coach o atleta)")
    public AssignmentResponse cancel(@PathVariable Long id) {
        return assignmentService.cancel(id);
    }

    @PostMapping("/{id}/propagate")
    @PreAuthorize("hasRole('COACH')")
    @Operation(summary = "Propagar cambios del bloque maestro a una asignacion (coach)",
            description = "Actualiza in-place la copia del atleta desde el bloque maestro. mode=FUTURE_ONLY (por " +
                    "defecto) refresca solo los dias no ejecutados; mode=FULL re-prescribe tambien los ya ejecutados " +
                    "(sin borrar lo que el atleta registro).")
    public AssignmentResponse propagate(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "FUTURE_ONLY") PropagationMode mode) {
        return assignmentService.propagate(id, mode);
    }

    @PostMapping("/propagate-block/{sourceBlockId}")
    @PreAuthorize("hasRole('COACH')")
    @Operation(summary = "Propagar cambios de un bloque maestro a TODOS sus atletas (coach)",
            description = "Aplica la propagacion a todas las asignaciones vivas hechas a partir de ese bloque maestro.")
    public List<AssignmentResponse> propagateBlock(
            @PathVariable Long sourceBlockId,
            @RequestParam(required = false, defaultValue = "FUTURE_ONLY") PropagationMode mode) {
        return assignmentService.propagateFromBlock(sourceBlockId, mode);
    }
}
