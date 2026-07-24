package com.businessbook.backend.adapter.out.persistence.contact;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the address table (polymorphic).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("address")
public class AddressEntity {

    @Id
    private UUID id;

    // Polymorphism
    @Column("addressable_type")
    private String addressableType;

    @Column("addressable_id")
    private UUID addressableId;

    // Type
    @Column("address_type")
    private String addressType;

    private String label;

    // Address components
    @Column("street_line_1")
    private String streetLine1;

    @Column("street_line_2")
    private String streetLine2;

    private String neighborhood;
    private String city;

    @Column("state_province")
    private String stateProvince;

    @Column("postal_code")
    private String postalCode;

    @Column("po_box")
    private String poBox;

    @Column("country_code")
    private String countryCode;

    // Geolocation
    private BigDecimal latitude;
    private BigDecimal longitude;

    // African context
    private String landmark;
    private String directions;

    // Flags
    @Column("is_default")
    private Boolean isDefault;

    @Column("is_public")
    private Boolean isPublic;

    // Audit
    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
