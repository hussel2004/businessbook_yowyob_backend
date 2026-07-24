package com.businessbook.backend.adapter.in.web.dto.kernel;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record IdentifyRequest(
        @NotBlank @Email String principal
) {}
