package com.businessbook.backend.adapter.in.web.dto.kernel;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Adresse à laquelle envoyer un lien. */
public record EmailRequest(@NotBlank @Email String email) {
}
