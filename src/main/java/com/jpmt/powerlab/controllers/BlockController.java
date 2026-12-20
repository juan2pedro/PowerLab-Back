package com.jpmt.powerlab.controllers;

import com.jpmt.powerlab.models.dto.ApiErrorResponse;
import com.jpmt.powerlab.models.dto.block.BlockRequest;
import com.jpmt.powerlab.models.dto.block.BlockResponse;
import com.jpmt.powerlab.models.dto.block.CopyWeekRequest;
import com.jpmt.powerlab.models.dto.block.DuplicateBlockRequest;
import com.jpmt.powerlab.models.dto.trainingsessiontemplate.TrainingSessionTemplateSummaryResponse;
import com.jpmt.powerlab.services.BlockService;
import com.jpmt.powerlab.services.TrainingSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
@RestController
@RequestMapping("/api/blocks")
@Tag(name = "Blocks", description = "APIs para gestionar bloques")
public class BlockController {

    private final BlockService blockService;
    private final TrainingSessionService trainingSessionService;

    public BlockController(BlockService blockService, TrainingSessionService trainingSessionService) {
        this.blockService = blockService;
        this.trainingSessionService = trainingSessionService;
    }

    @GetMapping()
    @Operation(summary = "List blocks", description = "Devuelve la lista completa de bloques")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successful operation",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockResponse.class)))
    })
    public ResponseEntity<List<BlockResponse>> findAllBlocks() {
        return ResponseEntity.ok(this.blockService.findAll());
    }


    @GetMapping("/{id}")
    @Operation(summary = "Get block by id")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Block found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockResponse.class))),
            @ApiResponse(responseCode = "404", description = "Block not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BlockResponse> findById(@Parameter(description = "ID del bloque") @PathVariable Long id) {
        return ResponseEntity.ok(this.blockService.findById(id));
    }

    @PostMapping
    @Operation(summary = "Create Block", description = "Crea un nuevo bloque",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Block payload",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockRequest.class))
            ))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Block created",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BlockResponse> save(@Valid @RequestBody BlockRequest block) {
        BlockResponse savedBlock = this.blockService.save(block);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(savedBlock.id())
                .toUri();
        return ResponseEntity.created(location).body(savedBlock);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update block",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Block payload",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockRequest.class))
            ))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Block updated",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Block not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BlockResponse> update(@Parameter(description = "ID del block") @PathVariable Long id,
                                                   @Valid @RequestBody BlockRequest block) {
        return ResponseEntity.ok(this.blockService.update(id, block));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete block")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Block deleted", content = @Content),
            @ApiResponse(responseCode = "404", description = "Block not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> deleteById(@Parameter(description = "ID del block") @PathVariable Long id) {
        this.blockService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/archive")
    @Operation(summary = "Archive block", description = "Archiva el bloque (seccion \"Terminados\").")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Block archived",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockResponse.class))),
            @ApiResponse(responseCode = "403", description = "Es una copia asignada (su estado lo marca la asignacion)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Block not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BlockResponse> archive(@Parameter(description = "ID del bloque") @PathVariable Long id) {
        return ResponseEntity.ok(this.blockService.archive(id));
    }

    @PostMapping("/{id}/unarchive")
    @Operation(summary = "Unarchive block", description = "Desarchiva el bloque.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Block unarchived",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockResponse.class))),
            @ApiResponse(responseCode = "403", description = "Es una copia asignada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Block not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BlockResponse> unarchive(@Parameter(description = "ID del bloque") @PathVariable Long id) {
        return ResponseEntity.ok(this.blockService.unarchive(id));
    }

    @PostMapping("/{id}/duplicate")
    @Operation(summary = "Duplicate block",
            description = "Copia profunda del bloque como nuevo bloque propio. Funciona con bloques archivados.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Block duplicated",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BlockResponse.class))),
            @ApiResponse(responseCode = "403", description = "Es una copia asignada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Block not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BlockResponse> duplicate(
            @Parameter(description = "ID del bloque") @PathVariable Long id,
            @RequestBody(required = false) @Valid DuplicateBlockRequest request) {
        BlockResponse created = this.blockService.duplicate(id, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/blocks/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/{blockId}/weeks/{week}/copy")
    @Operation(summary = "Copy a week within a block",
            description = "Copia las sesiones de una semana a otra. 409 si la semana destino tiene sesiones y replace=false.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Semana copiada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = TrainingSessionTemplateSummaryResponse.class))),
            @ApiResponse(responseCode = "400", description = "Semana origen vacia o targetWeek < 1",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Es una copia asignada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Block not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Semana destino ocupada (replace=false)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<List<TrainingSessionTemplateSummaryResponse>> copyWeek(
            @Parameter(description = "ID del bloque") @PathVariable Long blockId,
            @Parameter(description = "Semana origen") @PathVariable Integer week,
            @Valid @RequestBody CopyWeekRequest request) {
        List<TrainingSessionTemplateSummaryResponse> created =
                this.trainingSessionService.copyWeek(blockId, week, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{blockId}/weeks/{week}")
    @Operation(summary = "Clear a week within a block",
            description = "Elimina todas las sesiones (y sus sets) de una semana del bloque.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Semana vaciada", content = @Content),
            @ApiResponse(responseCode = "403", description = "Es una copia asignada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Block not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> clearWeek(
            @Parameter(description = "ID del bloque") @PathVariable Long blockId,
            @Parameter(description = "Semana a vaciar") @PathVariable Integer week) {
        this.trainingSessionService.clearWeek(blockId, week);
        return ResponseEntity.noContent().build();
    }
}
