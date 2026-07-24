package com.businessbook.backend.infrastructure.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class OrganizationCreatedEvent extends DomainEvent {

    private String name;
    private String slug;
    private String city;

    public OrganizationCreatedEvent(UUID organizationId, String name, String slug, String city) {
        super("organization.created", "organization", organizationId);
        this.name = name;
        this.slug = slug;
        this.city = city;
    }

    public static OrganizationCreatedEvent of(UUID id, String name, String slug, String city) {
        return new OrganizationCreatedEvent(id, name, slug, city);
    }
}
