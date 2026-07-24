package com.businessbook.backend.adapter.out.persistence.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalTime;
import java.util.UUID;

/**
 * R2DBC entity for the opening_hours table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("opening_hours")
public class OpeningHoursEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Transient
    @Builder.Default
    private boolean isNewEntity = true;

    @Column("agency_id")
    private UUID agencyId;

    @Column("day_of_week")
    private Integer dayOfWeek;

    @Column("opens_at")
    private LocalTime opensAt;

    @Column("closes_at")
    private LocalTime closesAt;

    @Column("is_closed")
    private Boolean isClosed;

    @Column("is_24h")
    private Boolean is24h;

    @Column("opens_at_2")
    private LocalTime opensAt2;

    @Column("closes_at_2")
    private LocalTime closesAt2;

    private String notes;

    @Override
    public boolean isNew() {
        return isNewEntity || id == null;
    }
}
