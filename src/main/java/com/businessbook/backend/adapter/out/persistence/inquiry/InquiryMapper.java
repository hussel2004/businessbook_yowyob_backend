package com.businessbook.backend.adapter.out.persistence.inquiry;

import com.businessbook.backend.domain.inquiry.model.Inquiry;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Inquiry entity.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface InquiryMapper {

    Inquiry toDomain(InquiryEntity entity);

    InquiryEntity toEntity(Inquiry domain);
}
