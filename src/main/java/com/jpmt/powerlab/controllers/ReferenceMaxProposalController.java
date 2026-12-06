package com.jpmt.powerlab.controllers;

import com.jpmt.powerlab.models.dto.referencemax.ProposalApplyRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxProposalResponse;
import com.jpmt.powerlab.services.AuthorizationService;
import com.jpmt.powerlab.services.ReferenceMaxProposalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reference-maxes/proposals")
@Tag(name = "Propuestas de RM", description = "Sugerencias de subida del RM de referencia que el coach resuelve.")
public class ReferenceMaxProposalController {

    private static final String ATHLETE_PARAM_DESC =
            "ID del atleta. Por defecto, el usuario actual. Un coach puede pasar el ID de un atleta suyo (relación activa); si no lo es, 403.";

    private final ReferenceMaxProposalService proposalService;
    private final AuthorizationService authorizationService;

    public ReferenceMaxProposalController(ReferenceMaxProposalService proposalService,
                                          AuthorizationService authorizationService) {
        this.proposalService = proposalService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    @Operation(summary = "Propuestas pendientes", description = "Bandeja de propuestas de subida del RM pendientes de resolver.")
    public List<ReferenceMaxProposalResponse> pending(
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveReadableAthlete(athleteId);
        return proposalService.pending(resolved);
    }

    @PostMapping("/{id}/apply")
    @Operation(summary = "Aplicar propuesta", description = "Crea el RM de referencia (valor/fecha ajustables) y marca la propuesta APPLIED.")
    public ResponseEntity<ReferenceMaxProposalResponse> apply(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid ProposalApplyRequest request,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveWritableAthlete(athleteId);
        return ResponseEntity.ok(proposalService.apply(id, resolved, request));
    }

    @PostMapping("/{id}/dismiss")
    @Operation(summary = "Ignorar propuesta", description = "Marca la propuesta DISMISSED sin tocar el RM de referencia.")
    public ResponseEntity<ReferenceMaxProposalResponse> dismiss(
            @PathVariable Long id,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveWritableAthlete(athleteId);
        return ResponseEntity.ok(proposalService.dismiss(id, resolved));
    }
}
