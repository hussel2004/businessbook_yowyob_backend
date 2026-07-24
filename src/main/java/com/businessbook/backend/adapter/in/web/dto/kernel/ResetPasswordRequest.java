package com.businessbook.backend.adapter.in.web.dto.kernel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank String resetToken,
        @NotBlank @Size(min = 10, max = 100, message = "Password must be between 10 and 100 characters")
        @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z0-9]).{10,}$",
                message = "Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character")
        String newPassword
) {}
