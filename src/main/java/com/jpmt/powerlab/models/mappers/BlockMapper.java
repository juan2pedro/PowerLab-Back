package com.jpmt.powerlab.models.mappers;

import com.jpmt.powerlab.models.domain.Block;
import com.jpmt.powerlab.models.dto.block.BlockRequest;
import com.jpmt.powerlab.models.dto.block.BlockResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.ERROR)
public interface BlockMapper {

    /**
     * Mapeo base (origin=OWN, assignment=null). Se usa para el bloque anidado en las respuestas de
     * sesiones; el enriquecimiento con la asignacion real lo hace BlockServiceImpl en /api/blocks.
     */
    @Mapping(target = "origin", expression = "java(com.jpmt.powerlab.models.domain.BlockOrigin.OWN)")
    @Mapping(target = "assignment", ignore = true)
    BlockResponse toResponse(Block entity);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "archivedAt", ignore = true)
    @Mapping(target = "contentUpdatedAt", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "owner", ignore = true)
    Block toEntity(BlockRequest dto);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "archivedAt", ignore = true)
    @Mapping(target = "contentUpdatedAt", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "owner", ignore = true)
    void updateEntityFromRequest(
            BlockRequest request,
           @MappingTarget Block entity
    );


}
