package com.jpmt.powerlab.controllers;

import com.jpmt.powerlab.models.domain.MainPattern;
import com.jpmt.powerlab.models.dto.complift.CompLiftRequest;
import com.jpmt.powerlab.models.dto.complift.CompLiftResponse;
import com.jpmt.powerlab.services.AuthorizationService;
import com.jpmt.powerlab.services.CompLiftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comp-lifts")
@Tag(name = "Comp Lifts", description = "Levantamientos de competición configurados por atleta. Determinan qué ejercicio se usa como referencia para calcular intensidades (%RM) por patrón de movimiento.")
public class CompLiftController {

    private static final String ATHLETE_PARAM_DESC =
            "ID del atleta. Por defecto, el usuario actual. Un coach puede pasar el ID de un atleta suyo (relación activa); si no lo es, 403.";

    private final CompLiftService compLiftService;
    private final AuthorizationService authorizationService;

    public CompLiftController(CompLiftService compLiftService, AuthorizationService authorizationService) {
        this.compLiftService = compLiftService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    @Operation(summary = "Comp lifts configurados",
            description = "Devuelve los levantamientos de competición configurados para el atleta. Si no tiene ninguno configurado, el sistema usa el fallback global.")
    public List<CompLiftResponse> getAll(
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveReadableAthlete(athleteId);
        return compLiftService.getAll(resolved);
    }

    @PutMapping("/{pattern}")
    @Operation(summary = "Configurar comp lift",
            description = "Establece el ejercicio de competición para un patrón de movimiento. Si ya había uno configurado, lo reemplaza.")
    public ResponseEntity<CompLiftResponse> set(
            @PathVariable MainPattern pattern,
            @RequestBody @Valid CompLiftRequest request,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveWritableAthlete(athleteId);
        return ResponseEntity.ok(compLiftService.set(resolved, pattern, request));
    }

    @DeleteMapping("/{pattern}")
    @Operation(summary = "Eliminar comp lift",
            description = "Elimina el comp lift configurado para el patrón. El sistema volverá a usar el fallback global.")
    public ResponseEntity<Void> delete(
            @PathVariable MainPattern pattern,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveWritableAthlete(athleteId);
        compLiftService.delete(resolved, pattern);
        return ResponseEntity.noContent().build();
    }
}
