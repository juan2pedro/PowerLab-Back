package com.jpmt.powerlab.controllers;

import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxResponse;
import com.jpmt.powerlab.services.AuthorizationService;
import com.jpmt.powerlab.services.ReferenceMaxService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reference-maxes")
@Tag(name = "RM de referencia", description = "Training max por ejercicio (timeline fechado) con el que se calculan los % de la programación.")
public class ReferenceMaxController {

    private static final String ATHLETE_PARAM_DESC =
            "ID del atleta. Por defecto, el usuario actual. Un coach puede pasar el ID de un atleta suyo (relación activa); si no lo es, 403.";

    private final ReferenceMaxService referenceMaxService;
    private final AuthorizationService authorizationService;

    public ReferenceMaxController(ReferenceMaxService referenceMaxService,
                                  AuthorizationService authorizationService) {
        this.referenceMaxService = referenceMaxService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    @Operation(summary = "RM vigentes", description = "RM de referencia vigente de cada ejercicio del atleta a una fecha (carry-forward).")
    public List<ReferenceMaxResponse> current(
            @Parameter(description = "Fecha de referencia (ISO 8601). Por defecto: hoy")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveReadableAthlete(athleteId);
        return referenceMaxService.current(resolved, asOf);
    }

    @GetMapping("/{exerciseId}/history")
    @Operation(summary = "Histórico del RM de un ejercicio", description = "Todos los valores fijados para el ejercicio, más reciente primero.")
    public List<ReferenceMaxResponse> history(
            @PathVariable Long exerciseId,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveReadableAthlete(athleteId);
        return referenceMaxService.history(resolved, exerciseId);
    }

    @PutMapping("/{exerciseId}")
    @Operation(summary = "Fijar el RM de un ejercicio",
            description = "Inserta una fila nueva en el timeline. Con effectiveFrom futuro, el valor anterior sigue vigente hasta esa fecha.")
    public ResponseEntity<ReferenceMaxResponse> set(
            @PathVariable Long exerciseId,
            @RequestBody @Valid ReferenceMaxRequest request,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveWritableAthlete(athleteId);
        return ResponseEntity.ok(referenceMaxService.set(resolved, exerciseId, request));
    }
}
