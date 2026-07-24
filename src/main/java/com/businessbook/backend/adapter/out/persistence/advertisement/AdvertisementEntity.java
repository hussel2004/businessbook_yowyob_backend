package com.businessbook.backend.adapter.out.persistence.advertisement;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("advertisement")
public class AdvertisementEntity {
    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    private String title;
    private String description;

    @Column("image_url")
    private String imageUrl;

    // DB column is link_url
    @Column("link_url")
    private String targetUrl;

    @Column("ad_type")
    private String adType;

    private String slot;
    private String status;

    @Column("start_date")
    private Instant startDate;

    @Column("end_date")
    private Instant endDate;

    @Column("is_active")
    private Boolean isActive;

    private Long impressions;
    private Long clicks;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
