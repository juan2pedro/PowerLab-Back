package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.Block;
import com.jpmt.powerlab.repositories.BlockAssignmentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Protege la copia que un atleta ejecuta de un bloque asignado por su coach: aunque el atleta sea el
 * dueno de esa copia, no puede reescribirla (su contenido lo controla el coach via propagacion). El
 * historial queda asi inmutable, incluso si la asignacion esta cancelada o terminada.
 */
@Component
public class BlockEditGuard {

    private final BlockAssignmentRepository assignmentRepository;

    public BlockEditGuard(BlockAssignmentRepository assignmentRepository) {
        this.assignmentRepository = assignmentRepository;
    }

    /** Lanza 403 (AccessDeniedException -> advice) si el bloque es una copia asignada. */
    public void assertEditable(Block block) {
        if (block != null && block.getId() != null
                && assignmentRepository.existsByAssignedBlock_Id(block.getId())) {
            throw new AccessDeniedException("No puedes editar un bloque asignado por tu coach.");
        }
    }

    /** Guard + marca el bloque con cambios de contenido sin propagar (Fase 2). */
    public void assertEditableAndTouch(Block block) {
        assertEditable(block);
        if (block != null) {
            block.touchContent();
        }
    }
}
