package com.businessbook.backend.adapter.out.persistence.verification;

import com.businessbook.backend.domain.verification.model.VerificationDocument;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for VerificationDocument entity.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface VerificationDocumentMapper {

    VerificationDocument toDomain(VerificationDocumentEntity entity);

    VerificationDocumentEntity toEntity(VerificationDocument domain);
}
