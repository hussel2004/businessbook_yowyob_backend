package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for user registration.
 */
public record RegisterRequest(
        @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,

        @NotBlank(message = "Password is required") @Size(min = 10, max = 100, message = "Password must be between 10 and 100 characters") @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z0-9]).{10,}$", message = "Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character") String password,

        @NotBlank(message = "Username is required") @Size(min = 3, max = 32, message = "Username must be between 3 and 32 characters") @Pattern(regexp = "^[A-Za-z0-9](?:[A-Za-z0-9._-]{1,30}[A-Za-z0-9])$", message = "Username must contain only letters, digits, dot, underscore or hyphen") String username,

        @Size(max = 100, message = "First name must be at most 100 characters") String firstName,

        @Size(max = 100, message = "Last name must be at most 100 characters") String lastName,

        @Size(max = 200, message = "Display name must be at most 200 characters") String displayName,

        String accountType) {
}
