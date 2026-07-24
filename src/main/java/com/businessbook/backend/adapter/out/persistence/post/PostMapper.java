package com.businessbook.backend.adapter.out.persistence.post;

import com.businessbook.backend.domain.post.model.Post;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Post entity.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface PostMapper {

    Post toDomain(PostEntity entity);

    @Mapping(target = "isNewEntity", constant = "true")
    PostEntity toEntity(Post domain);
}
