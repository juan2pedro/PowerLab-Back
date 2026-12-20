package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.ResourceNotFoundException;
import com.jpmt.powerlab.models.domain.Block;
import com.jpmt.powerlab.models.domain.BlockAssignment;
import com.jpmt.powerlab.models.domain.BlockOrigin;
import com.jpmt.powerlab.models.domain.User;
import com.jpmt.powerlab.models.dto.block.BlockAssignmentInfo;
import com.jpmt.powerlab.models.dto.block.BlockRequest;
import com.jpmt.powerlab.models.dto.block.BlockResponse;
import com.jpmt.powerlab.models.dto.block.DuplicateBlockRequest;
import com.jpmt.powerlab.models.mappers.BlockMapper;
import com.jpmt.powerlab.repositories.BlockAssignmentRepository;
import com.jpmt.powerlab.repositories.BlockRepository;
import com.jpmt.powerlab.security.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BlockServiceImpl implements BlockService{

    private final BlockRepository repository;
    private final BlockMapper blockMapper;
    private final CurrentUserProvider currentUserProvider;
    private final BlockAssignmentRepository assignmentRepository;
    private final BlockEditGuard blockEditGuard;
    private final BlockCopier blockCopier;

    public BlockServiceImpl(BlockRepository repository, BlockMapper blockMapper,
                            CurrentUserProvider currentUserProvider,
                            BlockAssignmentRepository assignmentRepository,
                            BlockEditGuard blockEditGuard, BlockCopier blockCopier) {
        this.repository = repository;
        this.blockMapper = blockMapper;
        this.currentUserProvider = currentUserProvider;
        this.assignmentRepository = assignmentRepository;
        this.blockEditGuard = blockEditGuard;
        this.blockCopier = blockCopier;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlockResponse> findAll() {
        List<Block> entities = repository.findByOwner_Id(currentUserProvider.currentUserId());
        if (entities.isEmpty()) {
            return List.of();
        }
        // Una sola consulta para las asignaciones de TODAS las copias (sin N+1).
        List<Long> ids = entities.stream().map(Block::getId).toList();
        Map<Long, BlockAssignment> byBlockId = assignmentRepository.findByAssignedBlock_IdIn(ids).stream()
                .collect(Collectors.toMap(a -> a.getAssignedBlock().getId(), Function.identity(), (a, b) -> a));
        return entities.stream().map(b -> toResponse(b, byBlockId.get(b.getId()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BlockResponse findById(Long id) {
        Block entity = repository.findByIdAndOwner_Id(id, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Block not found with id: " + id));
        return toResponse(entity, assignmentRepository.findByAssignedBlock_Id(id).orElse(null));
    }

    @Transactional
    @Override
    public BlockResponse save(BlockRequest block) {
        Block entity = blockMapper.toEntity(block);
        entity.setOwner(currentUserProvider.currentUser());
        Block saved = repository.save(entity);
        return toResponse(saved, null);
    }

    @Transactional
    @Override
    public BlockResponse update(Long id, BlockRequest block) {
        Block entity = repository.findByIdAndOwner_Id(id, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Block not found with id: " + id));
        blockEditGuard.assertEditable(entity);
        blockMapper.updateEntityFromRequest(block, entity);
        Block updated = repository.save(entity);
        return toResponse(updated, null);
    }

    @Transactional
    @Override
    public void deleteById(Long id) {
        Block entity = repository.findByIdAndOwner_Id(id, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", id));
        blockEditGuard.assertEditable(entity);
        repository.delete(entity);
    }

    @Transactional
    @Override
    public BlockResponse archive(Long id) {
        return setArchived(id, OffsetDateTime.now());
    }

    @Transactional
    @Override
    public BlockResponse unarchive(Long id) {
        return setArchived(id, null);
    }

    private BlockResponse setArchived(Long id, OffsetDateTime archivedAt) {
        Block block = repository.findByIdAndOwner_Id(id, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", id));
        blockEditGuard.assertEditable(block);
        block.setArchivedAt(archivedAt);
        return toResponse(repository.save(block), null);
    }

    @Transactional
    @Override
    public BlockResponse duplicate(Long id, DuplicateBlockRequest request) {
        User owner = currentUserProvider.currentUser();
        Block source = repository.findByIdAndOwner_Id(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", id));
        blockEditGuard.assertEditable(source);
        String name = (request != null && request.name() != null && !request.name().isBlank())
                ? request.name().trim()
                : source.getName() + " (copia)";
        Block copy = blockCopier.deepCopy(source, owner, name);
        return toResponse(copy, null);
    }

    /** Construye la respuesta enriquecida: origin/assignment segun exista una asignacion de la copia. */
    private BlockResponse toResponse(Block block, BlockAssignment assignment) {
        if (assignment == null) {
            return new BlockResponse(block.getId(), block.getName(), block.getNotes(), block.getCreatedAt(),
                    block.getArchivedAt(), BlockOrigin.OWN, null);
        }
        return new BlockResponse(block.getId(), block.getName(), block.getNotes(), block.getCreatedAt(),
                block.getArchivedAt(), BlockOrigin.ASSIGNED,
                new BlockAssignmentInfo(assignment.getId(), assignment.getAssignedBy().getUsername(),
                        assignment.getStatus()));
    }
}
