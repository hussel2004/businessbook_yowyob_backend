package com.businessbook.backend.adapter.out.persistence.notification;

import com.businessbook.backend.domain.notification.model.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Notification entity.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface NotificationMapper {

    Notification toDomain(NotificationEntity entity);

    NotificationEntity toEntity(Notification domain);
}
