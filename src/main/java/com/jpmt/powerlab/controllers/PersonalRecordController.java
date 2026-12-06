package com.jpmt.powerlab.controllers;

import com.jpmt.powerlab.models.dto.personalrecord.PersonalRecordDeclareRequest;
import com.jpmt.powerlab.models.dto.personalrecord.PersonalRecordResponse;
import com.jpmt.powerlab.services.AuthorizationService;
import com.jpmt.powerlab.services.PersonalRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/personal-records")
@Tag(name = "Récords personales", description = "Histórico materializado de marcas reales (hechos), distinto del RM de referencia.")
public class PersonalRecordController {

    private static final String ATHLETE_PARAM_DESC =
            "ID del atleta. Por defecto, el usuario actual. Un coach puede pasar el ID de un atleta suyo (relación activa); si no lo es, 403.";

    private final PersonalRecordService personalRecordService;
    private final AuthorizationService authorizationService;

    public PersonalRecordController(PersonalRecordService personalRecordService,
                                    AuthorizationService authorizationService) {
        this.personalRecordService = personalRecordService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    @Operation(summary = "Histórico de PR", description = "Marcas reales materializadas del atleta, más reciente primero. Opcionalmente filtra por ejercicio.")
    public List<PersonalRecordResponse> history(
            @Parameter(description = "Filtra por ejercicio (opcional)")
            @RequestParam(required = false) Long exerciseId,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveReadableAthlete(athleteId);
        return personalRecordService.history(resolved, exerciseId);
    }

    @PostMapping
    @Operation(summary = "Declarar un PR", description = "Registra un PR declarado o de competición (sin serie de origen). Puede fijar además el RM de referencia.")
    public ResponseEntity<PersonalRecordResponse> declare(
            @RequestBody @Valid PersonalRecordDeclareRequest request,
            @Parameter(description = ATHLETE_PARAM_DESC)
            @RequestParam(required = false) Long athleteId) {
        Long resolved = authorizationService.resolveWritableAthlete(athleteId);
        return ResponseEntity.status(HttpStatus.CREATED).body(personalRecordService.declare(resolved, request));
    }
}
