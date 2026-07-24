package com.businessbook.backend.infrastructure.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class OrganizationUpdatedEvent extends DomainEvent {

    private String name;
    private String slug;
    private String city;

    public OrganizationUpdatedEvent(UUID organizationId, String name, String slug, String city) {
        super("organization.updated", "organization", organizationId);
        this.name = name;
        this.slug = slug;
        this.city = city;
    }

    public static OrganizationUpdatedEvent of(UUID id, String name, String slug, String city) {
        return new OrganizationUpdatedEvent(id, name, slug, city);
    }
}
