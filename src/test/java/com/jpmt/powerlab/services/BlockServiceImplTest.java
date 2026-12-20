package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.models.dto.block.BlockResponse;
import com.jpmt.powerlab.models.dto.block.DuplicateBlockRequest;
import com.jpmt.powerlab.models.mappers.BlockMapper;
import com.jpmt.powerlab.repositories.BlockAssignmentRepository;
import com.jpmt.powerlab.repositories.BlockRepository;
import com.jpmt.powerlab.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BlockServiceImplTest {

    @Mock private BlockRepository repository;
    @Mock private BlockMapper blockMapper;
    @Mock private CurrentUserProvider currentUserProvider;
    @Mock private BlockAssignmentRepository assignmentRepository;
    @Mock private BlockCopier blockCopier;

    private BlockServiceImpl service;

    private static final Long OWNER_ID = 1L;
    private final User owner = User.builder().id(OWNER_ID).username("athlete").build();
    private final User coach = User.builder().id(2L).username("coach").build();

    @BeforeEach
    void setUp() {
        // Guard real sobre el repo mockeado: asi el test cubre tambien el 403 de copia asignada.
        BlockEditGuard guard = new BlockEditGuard(assignmentRepository);
        service = new BlockServiceImpl(repository, blockMapper, currentUserProvider,
                assignmentRepository, guard, blockCopier);
        lenient().when(currentUserProvider.currentUserId()).thenReturn(OWNER_ID);
        lenient().when(currentUserProvider.currentUser()).thenReturn(owner);
    }

    @Test
    void findAll_marksOriginAndAssignment_withSingleAssignmentQuery() {
        Block own = Block.builder().id(10L).name("Mine").owner(owner).build();
        Block copy = Block.builder().id(20L).name("From coach").owner(owner).build();
        BlockAssignment assignment = BlockAssignment.builder()
                .id(99L).assignedBlock(copy).assignedBy(coach).status(AssignmentStatus.ACTIVE).build();

        when(repository.findByOwner_Id(OWNER_ID)).thenReturn(List.of(own, copy));
        when(assignmentRepository.findByAssignedBlock_IdIn(List.of(10L, 20L)))
                .thenReturn(List.of(assignment));

        List<BlockResponse> result = service.findAll();

        BlockResponse ownResp = result.stream().filter(r -> r.id() == 10L).findFirst().orElseThrow();
        BlockResponse copyResp = result.stream().filter(r -> r.id() == 20L).findFirst().orElseThrow();
        assertEquals(BlockOrigin.OWN, ownResp.origin());
        assertNull(ownResp.assignment());
        assertEquals(BlockOrigin.ASSIGNED, copyResp.origin());
        assertEquals("coach", copyResp.assignment().coachUsername());
        assertEquals(AssignmentStatus.ACTIVE, copyResp.assignment().status());

        // Una sola consulta de asignaciones (sin N+1).
        verify(assignmentRepository, times(1)).findByAssignedBlock_IdIn(any());
        verify(assignmentRepository, never()).findByAssignedBlock_Id(anyLong());
    }

    @Test
    void archive_ownBlock_setsArchivedAt() {
        Block own = Block.builder().id(10L).name("Mine").owner(owner).build();
        when(repository.findByIdAndOwner_Id(10L, OWNER_ID)).thenReturn(Optional.of(own));
        when(assignmentRepository.existsByAssignedBlock_Id(10L)).thenReturn(false);
        when(repository.save(own)).thenAnswer(inv -> inv.getArgument(0));

        BlockResponse response = service.archive(10L);

        assertNotNull(own.getArchivedAt());
        assertNotNull(response.archivedAt());
    }

    @Test
    void archive_assignedCopy_throwsForbidden() {
        Block copy = Block.builder().id(20L).name("From coach").owner(owner).build();
        when(repository.findByIdAndOwner_Id(20L, OWNER_ID)).thenReturn(Optional.of(copy));
        when(assignmentRepository.existsByAssignedBlock_Id(20L)).thenReturn(true);

        assertThrows(AccessDeniedException.class, () -> service.archive(20L));
        verify(repository, never()).save(any());
    }

    @Test
    void duplicate_assignedCopy_throwsForbidden() {
        Block copy = Block.builder().id(20L).name("From coach").owner(owner).build();
        when(repository.findByIdAndOwner_Id(20L, OWNER_ID)).thenReturn(Optional.of(copy));
        when(assignmentRepository.existsByAssignedBlock_Id(20L)).thenReturn(true);

        assertThrows(AccessDeniedException.class,
                () -> service.duplicate(20L, new DuplicateBlockRequest(null)));
        verify(blockCopier, never()).deepCopy(any(), any(), any());
    }

    @Test
    void duplicate_ownBlock_defaultName() {
        Block own = Block.builder().id(10L).name("Mine").owner(owner).build();
        Block created = Block.builder().id(11L).name("Mine (copia)").owner(owner).build();
        when(repository.findByIdAndOwner_Id(10L, OWNER_ID)).thenReturn(Optional.of(own));
        when(assignmentRepository.existsByAssignedBlock_Id(10L)).thenReturn(false);
        when(blockCopier.deepCopy(own, owner, "Mine (copia)")).thenReturn(created);

        BlockResponse response = service.duplicate(10L, new DuplicateBlockRequest(null));

        assertEquals(11L, response.id());
        assertEquals(BlockOrigin.OWN, response.origin());
    }

    @Test
    void update_assignedCopy_throwsForbidden() {
        Block copy = Block.builder().id(20L).name("From coach").owner(owner).build();
        when(repository.findByIdAndOwner_Id(20L, OWNER_ID)).thenReturn(Optional.of(copy));
        when(assignmentRepository.existsByAssignedBlock_Id(20L)).thenReturn(true);

        assertThrows(AccessDeniedException.class,
                () -> service.update(20L, new com.jpmt.powerlab.models.dto.block.BlockRequest("x", null)));
        verify(repository, never()).save(any());
    }
}
