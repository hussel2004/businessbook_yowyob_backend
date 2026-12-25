package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for organization.
 */
public record OrganizationResponse(
        UUID id,
        UUID ownerId,
        String code,
        String longName,
        String shortName,
        String slug,
        String tagline,
        String description,
        String logoUrl,
        String logoThumbnailUrl,
        String coverImageUrl,
        String legalForm,
        String registrationNumber,
        String taxNumber,
        Integer yearFounded,
        String employeeCountRange,
        String annualRevenueRange,
        BigDecimal capital,
        String websiteUrl,
        String spokenLanguages,
        String acceptedPaymentMethods,
        String status,
        Boolean isVerified,
        Instant verifiedAt,
        Boolean isFeatured,
        Instant featuredUntil,
        String keywords,
        UUID categoryId,
        Integer profileCompletionPct,
        Instant createdAt,
        Instant updatedAt,
        java.util.List<ContactInfoResponse> contacts,
        String categoryName,
        BigDecimal averageRating,
        Integer reviewCount,
        String city,
        BigDecimal latitude,
        BigDecimal longitude,
        /** Faux tant que le kernel n'a pas enregistré l'entreprise : à afficher, jamais à masquer. */
        Boolean kernelLinked,
        /** Commandes, réservations ou demandes de devis ouvertes sur le site */
        Boolean acceptsOrders,
        /** OWNER, ADMIN, MANAGER ou STAFF ; renseigné seulement dans « mes entreprises ». */
        String viewerRole) {

    public OrganizationResponse withViewerRole(String role) {
        return new OrganizationResponse(id, ownerId, code, longName, shortName, slug, tagline, description, logoUrl,
                logoThumbnailUrl, coverImageUrl, legalForm, registrationNumber, taxNumber, yearFounded,
                employeeCountRange, annualRevenueRange, capital, websiteUrl, spokenLanguages, acceptedPaymentMethods,
                status, isVerified, verifiedAt, isFeatured, featuredUntil, keywords, categoryId, profileCompletionPct,
                createdAt, updatedAt, contacts, categoryName, averageRating, reviewCount, city, latitude, longitude,
                kernelLinked, acceptsOrders, role);
    }
}
