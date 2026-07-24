package com.businessbook.backend.adapter.out.persistence.actor;

import com.businessbook.backend.domain.actor.model.Actor;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Actor domain model and entity conversion.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface ActorMapper {

    Actor toDomain(ActorEntity entity);

    ActorEntity toEntity(Actor domain);
}
