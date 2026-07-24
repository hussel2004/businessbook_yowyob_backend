package com.businessbook.backend.adapter.out.persistence.user;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("user_verification_token")
public class VerificationTokenEntity {
    @Id
    private UUID id;

    @Column("user_id")
    private UUID userId;

    private String token;

    @Column("token_type")
    private String tokenType;

    @Column("expires_at")
    private Instant expiresAt;

    @Column("created_at")
    private Instant createdAt;

    @Column("used_at")
    private Instant usedAt;
}
