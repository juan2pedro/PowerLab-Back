package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.dto.block.BlockRequest;
import com.jpmt.powerlab.models.dto.block.BlockResponse;
import com.jpmt.powerlab.models.dto.block.DuplicateBlockRequest;

import java.util.List;


public interface BlockService {

    List<BlockResponse> findAll();

    BlockResponse findById(Long id);

    BlockResponse save(BlockRequest block);

    BlockResponse update(Long id, BlockRequest block);

    void deleteById(Long id);

    /** Archiva el bloque (seccion "Terminados"). 404 si no es tuyo; 403 si es copia asignada. */
    BlockResponse archive(Long id);

    /** Desarchiva el bloque. 404 si no es tuyo; 403 si es copia asignada. */
    BlockResponse unarchive(Long id);

    /** Duplica el bloque (copia profunda) como nuevo bloque propio. 403 si es copia asignada. */
    BlockResponse duplicate(Long id, DuplicateBlockRequest request);
}
