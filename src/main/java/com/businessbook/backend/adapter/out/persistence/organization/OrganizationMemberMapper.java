package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.OrganizationMember;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for OrganizationMember domain/entity conversion.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface OrganizationMemberMapper {

    OrganizationMember toDomain(OrganizationMemberEntity entity);

    OrganizationMemberEntity toEntity(OrganizationMember domain);
}
