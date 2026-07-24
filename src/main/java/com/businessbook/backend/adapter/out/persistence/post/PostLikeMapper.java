package com.businessbook.backend.adapter.out.persistence.post;

import com.businessbook.backend.domain.post.model.PostLike;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for PostLike entity.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface PostLikeMapper {

    PostLike toDomain(PostLikeEntity entity);

    PostLikeEntity toEntity(PostLike domain);
}
