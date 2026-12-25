package com.businessbook.backend.adapter.out.persistence.actor;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the actor table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("actor")
public class ActorEntity {

    @Id
    private UUID id;

    @Column("user_id")
    private UUID userId;

    @Column("actor_type")
    private String actorType;

    @Column("display_name")
    private String displayName;

    @Column("first_name")
    private String firstName;

    @Column("last_name")
    private String lastName;

    private String email;

    private String bio;

    @Column("avatar_url")
    private String avatarUrl;

    @Column("avatar_thumbnail_url")
    private String avatarThumbnailUrl;

    private String city;

    @Column("country_code")
    private String countryCode;

    @Column("language_preference")
    private String languagePreference;

    private String timezone;

    @Column("kernel_business_actor_id")
    private UUID kernelBusinessActorId;

    @Column("account_type")
    private String accountType;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
