package com.businessbook.backend.adapter.out.persistence.suggestion;

import com.businessbook.backend.domain.suggestion.model.Suggestion;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * MapStruct mapper for Suggestion entity.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SuggestionMapper {

    Suggestion toDomain(SuggestionEntity entity);

    SuggestionEntity toEntity(Suggestion domain);
}
