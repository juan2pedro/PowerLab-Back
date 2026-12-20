package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.Block;
import com.jpmt.powerlab.repositories.BlockAssignmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlockEditGuardTest {

    @Mock private BlockAssignmentRepository assignmentRepository;
    @InjectMocks private BlockEditGuard guard;

    @Test
    void assertEditable_assignedCopy_throwsForbidden() {
        Block copy = Block.builder().id(200L).name("Peaking").build();
        when(assignmentRepository.existsByAssignedBlock_Id(200L)).thenReturn(true);

        assertThrows(AccessDeniedException.class, () -> guard.assertEditable(copy));
    }

    @Test
    void assertEditableAndTouch_ownBlock_touchesContent() {
        Block own = Block.builder().id(100L).name("Master").build();
        when(assignmentRepository.existsByAssignedBlock_Id(100L)).thenReturn(false);

        guard.assertEditableAndTouch(own);

        assertNotNull(own.getContentUpdatedAt(), "un bloque propio editable debe marcar contentUpdatedAt");
    }

    @Test
    void assertEditable_transientBlock_noLookup() {
        // Un bloque sin id (aun no persistido) no puede ser copia asignada: no consulta el repo.
        assertDoesNotThrow(() -> guard.assertEditable(Block.builder().build()));
    }
}
