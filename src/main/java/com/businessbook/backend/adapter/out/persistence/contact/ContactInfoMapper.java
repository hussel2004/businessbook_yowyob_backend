package com.businessbook.backend.adapter.out.persistence.contact;

import com.businessbook.backend.domain.contact.model.ContactInfo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for ContactInfo domain model and entity.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface ContactInfoMapper {

    ContactInfo toDomain(ContactInfoEntity entity);

    @Mapping(target = "isNewEntity", ignore = true)
    ContactInfoEntity toEntity(ContactInfo domain);
}
