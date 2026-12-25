package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.Size;

/**
 * Request DTO for updating actor profile.
 */
public record UpdateActorRequest(
        @Size(max = 100, message = "Display name must be at most 100 characters") String displayName,

        @Size(max = 50, message = "First name must be at most 50 characters") String firstName,

        @Size(max = 50, message = "Last name must be at most 50 characters") String lastName,

        @Size(max = 500) String avatarUrl,

        @Size(max = 500, message = "Bio must be at most 500 characters") String bio,

        @Size(max = 100, message = "City must be at most 100 characters") String city,

        @Size(max = 2, message = "Country code must be 2 characters") String countryCode,

        @Size(max = 10, message = "Language preference must be at most 10 characters") String languagePreference,

        @Size(max = 50, message = "Timezone must be at most 50 characters") String timezone) {
}
