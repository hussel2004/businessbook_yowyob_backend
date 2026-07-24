package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request DTO for updating an organization.
 */
public record UpdateOrganizationRequest(
                @Size(max = 255, message = "Long name must be at most 255 characters") String longName,

                @Size(max = 100, message = "Short name must be at most 100 characters") String shortName,

                @Size(max = 255, message = "Tagline must be at most 255 characters") String tagline,

                String description,

                @Size(max = 500, message = "Logo URL must be at most 500 characters") String logoUrl,

                @Size(max = 500, message = "Logo thumbnail URL must be at most 500 characters") String logoThumbnailUrl,

                @Size(max = 500, message = "Cover image URL must be at most 500 characters") String coverImageUrl,

                @Size(max = 100, message = "Legal form must be at most 100 characters") String legalForm,

                @Size(max = 100, message = "Registration number must be at most 100 characters") String registrationNumber,

                @Size(max = 100, message = "Tax number must be at most 100 characters") String taxNumber,

                Integer yearFounded,

                @Size(max = 50, message = "Employee count range must be at most 50 characters") String employeeCountRange,

                @Size(max = 50, message = "Annual revenue range must be at most 50 characters") String annualRevenueRange,

                BigDecimal capital,

                @Size(max = 500, message = "Website URL must be at most 500 characters") String websiteUrl,

                String spokenLanguages,

                String acceptedPaymentMethods,

                String keywords,

                UUID categoryId, // Category to assign to the organization

                java.util.List<UpdateContactInfoRequest> contacts) {
}
