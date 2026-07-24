package com.businessbook.backend.adapter.out.persistence.favorite;

import com.businessbook.backend.domain.favorite.model.Favorite;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface FavoriteMapper {

    Favorite toDomain(FavoriteEntity entity);

    @Mapping(target = "newFavorite", ignore = true)
    FavoriteEntity toEntity(Favorite domain);
}
