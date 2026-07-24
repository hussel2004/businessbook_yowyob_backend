package com.businessbook.backend.adapter.out.persistence.media;

import com.businessbook.backend.domain.media.model.Media;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Media entity.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface MediaMapper {

    Media toDomain(MediaEntity entity);

    MediaEntity toEntity(Media domain);
}
