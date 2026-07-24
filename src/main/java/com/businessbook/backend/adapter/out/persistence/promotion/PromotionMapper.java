package com.businessbook.backend.adapter.out.persistence.promotion;

import com.businessbook.backend.domain.promotion.model.Promotion;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Promotion entity.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface PromotionMapper {

    Promotion toDomain(PromotionEntity entity);

    @Mapping(target = "isNewEntity", constant = "true")
    PromotionEntity toEntity(Promotion domain);
}
