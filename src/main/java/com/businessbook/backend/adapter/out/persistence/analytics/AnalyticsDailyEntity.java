package com.businessbook.backend.adapter.out.persistence.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("analytics_daily")
public class AnalyticsDailyEntity {

    @Id
    private UUID id;

    @Column("target_type")
    private String targetType;

    @Column("target_id")
    private UUID targetId;

    @Column("date")
    private LocalDate date;

    @Column("views")
    private Integer views;

    @Column("unique_views")
    private Integer uniqueViews;

    @Column("clicks_phone")
    private Integer clicksPhone;

    @Column("clicks_website")
    private Integer clicksWebsite;

    @Column("clicks_whatsapp")
    private Integer clicksWhatsapp;

    @Column("clicks_email")
    private Integer clicksEmail;

    @Column("clicks_directions")
    private Integer clicksDirections;

    @Column("search_appearances")
    private Integer searchAppearances;

    @Column("favorites_added")
    private Integer favoritesAdded;

    @Column("shares")
    private Integer shares;
}
