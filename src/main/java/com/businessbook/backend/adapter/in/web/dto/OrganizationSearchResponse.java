package com.businessbook.backend.adapter.in.web.dto;

import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;
import java.util.List;

public record OrganizationSearchResponse(
        String id,
        String longName,
        String shortName,
        String slug,
        String description,
        String tagline,
        List<String> categories,
        String city,
        String neighborhood,
        GeoPoint location,
        Float rating,
        Boolean isVerified,
        Boolean isFeatured) {
    public static OrganizationSearchResponse from(OrganizationDocument doc) {
        return new OrganizationSearchResponse(
                doc.getId(),
                doc.getLongName(),
                doc.getShortName(),
                doc.getSlug(),
                doc.getDescription(),
                doc.getTagline(),
                doc.getCategories(),
                doc.getCity(),
                doc.getNeighborhood(),
                doc.getLocation(),
                doc.getRating(),
                doc.getIsVerified(),
                doc.getIsFeatured());
    }
}
