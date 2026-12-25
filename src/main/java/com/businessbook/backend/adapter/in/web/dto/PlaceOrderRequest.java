package com.businessbook.backend.adapter.in.web.dto;

import com.businessbook.backend.application.activity.OrderKind;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Commande, réservation ou demande de devis.
 *
 * @param id            identifiant tiré au sort par le navigateur : renvoyer la même demande ne la double pas
 * @param slot          début du créneau, pour une réservation
 * @param expectedPrice prix unitaire affiché au client ; s'il a changé, la demande est refusée
 */
public record PlaceOrderRequest(
        @NotNull UUID id,
        @NotNull OrderKind kind,
        UUID serviceId,
        @Min(value = 1, message = "La quantité commence à 1.") @Max(value = 1000, message = "1000 au plus.") Integer quantity,
        OffsetDateTime slot,
        UUID agencyId,
        @NotBlank(message = "Indiquez votre nom.") @Size(max = 200, message = "200 caractères au plus.") String customerName,
        @NotNull(message = "Indiquez un numéro où vous joindre.")
        @Pattern(regexp = " *\\+?[0-9](?:[ .()-]*[0-9]){7,14} *", message = "Ce numéro de téléphone n'est pas valide.")
        String customerPhone,
        @Size(max = 2000, message = "2000 caractères au plus.") String note,
        BigDecimal expectedPrice) {
}
