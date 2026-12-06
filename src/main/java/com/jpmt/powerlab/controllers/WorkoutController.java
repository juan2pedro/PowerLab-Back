package com.jpmt.powerlab.controllers;

import com.jpmt.powerlab.models.dto.ApiErrorResponse;
import com.jpmt.powerlab.models.dto.assignment.NextWorkoutResponse;
import com.jpmt.powerlab.models.dto.workoutentry.WorkoutEntryCreateRequest;
import com.jpmt.powerlab.models.dto.workoutentry.WorkoutEntryResponse;
import com.jpmt.powerlab.models.dto.workoutentry.WorkoutEntryUpdateRequest;
import com.jpmt.powerlab.models.dto.workoutsession.*;
import com.jpmt.powerlab.models.dto.workoutset.WorkoutSetRequest;
import com.jpmt.powerlab.models.dto.workoutset.WorkoutSetResponse;
import com.jpmt.powerlab.models.dto.workoutset.WorkoutSetWithExerciseRequest;
import com.jpmt.powerlab.services.AssignmentService;
import com.jpmt.powerlab.services.WorkoutService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/workouts")
@Tag(name = "Workouts", description = "APIs para gestionar sesiones de entrenamiento, entradas y series")
public class WorkoutController {

    private final WorkoutService workoutService;
    private final AssignmentService assignmentService;
    private static final Logger logger = LoggerFactory.getLogger(WorkoutController.class);

    public WorkoutController(WorkoutService workoutService, AssignmentService assignmentService) {
        this.workoutService = workoutService;
        this.assignmentService = assignmentService;
    }

    @GetMapping("/next")
    @Operation(
            summary = "Next planned day of the active assigned block",
            description = "Devuelve el primer dia (orden weekNumber, dayIndex desde startWeek) del bloque asignado " +
                    "ACTIVE que el atleta aun no ha ejecutado. 204 si no hay bloque activo o ya se completo. " +
                    "El atleta consulta el suyo; un coach puede pasar ?athleteId para ver el de su atleta."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Siguiente dia planificado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = NextWorkoutResponse.class))
            ),
            @ApiResponse(responseCode = "204", description = "No hay bloque activo o el bloque esta completo", content = @Content)
    })
    public ResponseEntity<NextWorkoutResponse> getNextWorkout(
            @Parameter(description = "Id del atleta (solo coach; por defecto el usuario actual)")
            @RequestParam(required = false) Long athleteId) {
        return assignmentService.nextWorkout(athleteId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    // ============================================================================
    // WORKOUT SESSIONS - Sesiones de entrenamiento (GET, POST, DELETE)
    // ============================================================================

    @GetMapping("/range")
    @Operation(
            summary = "List sessions by date range",
            description = "Obtiene un listado de sesiones en un rango de fechas (por defecto últimos 30 días). Fechas en formato ISO 8601 (YYYY-MM-DD)"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de sesiones obtenida exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSessionSummaryResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Rango de fechas inválido",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<List<WorkoutSessionSummaryResponse>> getWorkoutSessionsByRange(
            @Parameter(description = "Fecha inicio en formato ISO 8601 (YYYY-MM-DD). Por defecto: hace 30 días")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Fecha fin en formato ISO 8601 (YYYY-MM-DD). Por defecto: hoy")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        if (from == null) from = LocalDate.now().minusDays(30);
        if (to == null) to = LocalDate.now();

        List<WorkoutSessionSummaryResponse> sessions = workoutService.findAllWorkoutSessionsByDateRange(from, to);
        return ResponseEntity.ok(sessions);
    }

    @GetMapping("/day")
    @Operation(
            summary = "Get full workout by date",
            description = "Obtiene la sesión de entrenamiento completa con todas sus entradas y series para una fecha específica"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Sesión del día encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutDayResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No existe sesión para la fecha especificada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutDayResponse> getFullWorkoutByDate(
            @Parameter(description = "Fecha en formato ISO 8601 (YYYY-MM-DD). Por defecto: hoy")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        if (date == null) date = LocalDate.now();

        return  workoutService.findFullDayByDate(date).map(
                ResponseEntity::ok).orElseGet(() ->
                 ResponseEntity.noContent().build());

    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get workout session by ID",
            description = "Obtiene el detalle completo de una sesión de entrenamiento incluyendo sus entradas y series"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Sesión encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSessionDetailResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Sesión no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutSessionDetailResponse> getWorkoutById(
            @Parameter(description = "ID de la sesión") @PathVariable Long id) {
        WorkoutSessionDetailResponse session = workoutService.findWorkoutById(id);
        return ResponseEntity.ok(session);
    }

    @PatchMapping("/{id}/status")
    @Operation(
            summary = "Update workout session status",
            description = "Actualiza el estado de una sesión (IN_PROGRESS, COMPLETED, PARTIAL, SKIPPED). " +
                    "El estado es intención explícita del usuario: la adherencia y las rachas solo cuentan sesiones " +
                    "COMPLETED o PARTIAL."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Estado actualizado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSessionDetailResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Sesión no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutSessionDetailResponse> updateWorkoutStatus(
            @Parameter(description = "ID de la sesión") @PathVariable Long id,
            @Valid @RequestBody WorkoutSessionStatusRequest request) {
        return ResponseEntity.ok(workoutService.updateWorkoutStatus(id, request.status()));
    }

    @PostMapping
    @Operation(
            summary = "Create free workout session",
            description = "Crea una nueva sesión de entrenamiento libre (sin plantilla). Usar /template/{templateId} para crear desde plantilla",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos de la sesión a crear",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSessionRequest.class))
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Sesión creada exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSessionDetailResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida (validación fallida)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutSessionDetailResponse> createWorkoutSession(
            @Valid @RequestBody WorkoutSessionRequest session) {
        WorkoutSessionDetailResponse createdSession = workoutService.saveWorkoutSession(session);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdSession.id())
                .toUri();
        return ResponseEntity.created(location).body(createdSession);
    }

    @PostMapping("/template/{templateId}")
    @Operation(
            summary = "Create workout session from template",
            description = "Crea una nueva sesión de entrenamiento basada en una plantilla de programación existente. Hereda ejercicios y sets de la plantilla",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos de la sesión (fecha, notas, etc.)",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSessionRequest.class))
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Sesión creada exitosamente desde la plantilla",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSessionDetailResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida (validación fallida)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Plantilla de programación no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutSessionDetailResponse> createWorkoutFromTemplate(
            @Parameter(description = "ID de la plantilla de programación") @PathVariable Long templateId,
            @Valid @RequestBody WorkoutSessionRequest session) {
        WorkoutSessionDetailResponse createdSession = workoutService.createWorkoutFromTemplate(templateId, session);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdSession.id())
                .toUri();
        return ResponseEntity.created(location).body(createdSession);
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete workout session",
            description = "Elimina una sesión de entrenamiento y todas sus entradas y series asociadas"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Sesión eliminada exitosamente",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Sesión no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<Void> deleteWorkoutById(
            @Parameter(description = "ID de la sesión") @PathVariable Long id) {
        workoutService.deleteWorkoutById(id);
        return ResponseEntity.noContent().build();
    }

    // ============================================================================
    // WORKOUT ENTRIES - Entradas de ejercicios dentro de sesiones (POST, PUT, DELETE)
    // ============================================================================

    @PostMapping("/entries")
    @Operation(
            summary = "Create workout entry (exercise)",
            description = "Añade una nueva entrada (ejercicio) a una sesión de entrenamiento existente",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos de la entrada (ejercicio, sesión, etc.)",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutEntryCreateRequest.class))
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Entrada creada exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutEntryResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida (validación fallida)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Sesión o ejercicio no encontrado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutEntryResponse> addWorkoutEntry(
            @Valid @RequestBody WorkoutEntryCreateRequest entry) {
        WorkoutEntryResponse createdEntry = workoutService.saveWorkoutEntry(entry);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdEntry.id())
                .toUri();
        return ResponseEntity.created(location).body(createdEntry);
    }

    @PutMapping("/entries/{id}")
    @Operation(
            summary = "Update workout entry",
            description = "Actualiza una entrada existente (modificar datos del ejercicio registrado)",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos actualizados de la entrada",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutEntryUpdateRequest.class))
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Entrada actualizada exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutEntryResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida (validación fallida)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Entrada no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutEntryResponse> updateWorkoutEntry(
            @Parameter(description = "ID de la entrada") @PathVariable Long id,
            @Valid @RequestBody WorkoutEntryUpdateRequest entry) {
        WorkoutEntryResponse updatedEntry = workoutService.updateEntry(id, entry);
        return ResponseEntity.ok(updatedEntry);
    }

    @DeleteMapping("/entries/{id}")
    @Operation(
            summary = "Delete workout entry",
            description = "Elimina una entrada de ejercicio y todas sus series asociadas"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Entrada eliminada exitosamente",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Entrada no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<Void> deleteWorkoutEntryById(
            @Parameter(description = "ID de la entrada") @PathVariable Long id) {
        workoutService.deleteWorkoutEntryById(id);
        return ResponseEntity.noContent().build();
    }

    // ============================================================================
    // WORKOUT SETS - Series dentro de entradas (GET, POST, PUT, DELETE)
    // ============================================================================

    @GetMapping("/{workoutId}/entries/{entryId}/sets")
    @Operation(
            summary = "List sets for an entry",
            description = "Obtiene todas las series registradas para una entrada de ejercicio específica"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de series obtenida exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSetResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Entrada o sesión no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<List<WorkoutSetResponse>> getWorkoutSetsByEntryId(
            @Parameter(description = "ID de la sesión (contexto)") @PathVariable Long workoutId,
            @Parameter(description = "ID de la entrada") @PathVariable Long entryId) {
        List<WorkoutSetResponse> sets = workoutService.findAllWorkoutSets(entryId);
        return ResponseEntity.ok(sets);
    }

    @PostMapping("/{workoutId}/sets")
    @Operation(
            summary = "Create workout set by exercise (lazy entry)",
            description = "Crea una serie identificando el ejercicio. Si todavía no existe una entry para ese ejercicio en el workout, se crea de forma transparente a partir del SetTemplate correspondiente del template. Devuelve la entry completa para que el frontend conozca el entryId y pueda usar los endpoints existentes.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos del set (exerciseId, peso, reps, RPE, etc.)",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSetWithExerciseRequest.class))
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Set creado exitosamente (entry creada si no existía)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutDayResponse.WorkoutDayEntry.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida o ejercicio no planificado en el template del workout",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Workout o template no encontrado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutDayResponse.WorkoutDayEntry> addWorkoutSetByExercise(
            @Parameter(description = "ID del workout") @PathVariable Long workoutId,
            @Valid @RequestBody WorkoutSetWithExerciseRequest request) {
        WorkoutDayResponse.WorkoutDayEntry entry = workoutService.addSetByExercise(workoutId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{entryId}")
                .buildAndExpand(entry.entryId())
                .toUri();
        return ResponseEntity.created(location).body(entry);
    }

    @PostMapping("/{workoutId}/entries/{entryId}/sets")
    @Operation(
            summary = "Create workout set",
            description = "Añade una nueva serie (set) a una entrada de ejercicio existente con peso, repeticiones, etc.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos del set a crear (peso, reps, RPE, notas, etc.)",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSetRequest.class))
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Serie creada exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSetResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida (validación fallida)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Entrada o sesión no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutSetResponse> addWorkoutSet(
            @Parameter(description = "ID de la sesión (contexto)") @PathVariable Long workoutId,
            @Parameter(description = "ID de la entrada") @PathVariable Long entryId,
            @Valid @RequestBody WorkoutSetRequest workoutSet) {
        WorkoutSetResponse createdSet = workoutService.saveWorkoutSet(entryId, workoutSet);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdSet.id())
                .toUri();
        return ResponseEntity.created(location).body(createdSet);
    }

    @PutMapping("/{workoutId}/entries/{entryId}/sets/{setId}")
    @Operation(
            summary = "Update workout set",
            description = "Actualiza una serie existente (modificar peso, repeticiones, RPE, notas, etc.)",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos actualizados del set",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSetRequest.class))
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Serie actualizada exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = WorkoutSetResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida (validación fallida)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Serie, entrada o sesión no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<WorkoutSetResponse> updateWorkoutSet(
            @Parameter(description = "ID de la sesión (contexto)") @PathVariable Long workoutId,
            @Parameter(description = "ID de la entrada (contexto)") @PathVariable Long entryId,
            @Parameter(description = "ID de la serie") @PathVariable Long setId,
            @Valid @RequestBody WorkoutSetRequest workoutSet) {
        WorkoutSetResponse updatedSet = workoutService.updateWorkoutSet(setId, workoutSet);
        return ResponseEntity.ok(updatedSet);
    }

    @DeleteMapping("/{workoutId}/entries/{entryId}/sets/{setId}")
    @Operation(
            summary = "Delete workout set",
            description = "Elimina una serie específica de una entrada de ejercicio"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Serie eliminada exitosamente",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Serie, entrada o sesión no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<Void> deleteWorkoutSetById(
            @Parameter(description = "ID de la sesión (contexto)") @PathVariable Long workoutId,
            @Parameter(description = "ID de la entrada (contexto)") @PathVariable Long entryId,
            @Parameter(description = "ID de la serie") @PathVariable Long setId) {
        logger.info("Deleting workout set id={} for workoutId={} entryId={}", setId, workoutId, entryId);
        workoutService.deleteWorkoutSetById(setId);
        return ResponseEntity.noContent().build();
    }
}
