package com.businessbook.backend.domain.actor.model;

import com.businessbook.backend.domain.user.model.AccountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing an actor (user profile).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Actor {

    private UUID id;
    private UUID userId;

    // Identity
    private String actorType;
    private String displayName;
    private String firstName;
    private String lastName;
    private String bio;

    /** Adresse vérifiée par le kernel. Privée : ne jamais la mettre dans une réponse publique. */
    private String email;

    // Avatar
    private String avatarUrl;
    private String avatarThumbnailUrl;

    // Location
    private String city;
    private String countryCode;

    // Preferences
    private String languagePreference;
    private String timezone;

    // Kernel sync
    private UUID kernelBusinessActorId;

    // Self-service business owner upgrade (voir POST /api/actors/me/become-business-owner)
    private AccountType accountType;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Get the full name of the actor.
     */
    public String getFullName() {
        if (firstName == null && lastName == null) {
            return displayName;
        }
        StringBuilder sb = new StringBuilder();
        if (firstName != null) {
            sb.append(firstName);
        }
        if (lastName != null) {
            if (!sb.isEmpty()) {
                sb.append(" ");
            }
            sb.append(lastName);
        }
        return sb.toString();
    }

    public boolean isBusinessOwner() {
        return accountType == AccountType.BUSINESS;
    }
}
