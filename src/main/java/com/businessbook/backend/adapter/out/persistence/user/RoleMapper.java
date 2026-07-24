package com.businessbook.backend.adapter.out.persistence.user;

import com.businessbook.backend.domain.user.model.Role;
import com.businessbook.backend.domain.user.model.UserRole;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Role and UserRole domain/entity conversion.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface RoleMapper {

    Role toDomain(RoleEntity entity);

    RoleEntity toEntity(Role domain);

    UserRole toDomain(UserRoleEntity entity);

    UserRoleEntity toEntity(UserRole domain);
}
