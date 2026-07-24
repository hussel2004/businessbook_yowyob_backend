package com.businessbook.backend.adapter.out.persistence.contact;

import com.businessbook.backend.domain.contact.model.Address;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for Address domain model and entity.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface AddressMapper {

    Address toDomain(AddressEntity entity);

    AddressEntity toEntity(Address domain);
}
