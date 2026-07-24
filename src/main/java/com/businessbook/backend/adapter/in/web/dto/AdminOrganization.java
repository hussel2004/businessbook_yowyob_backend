package com.businessbook.backend.adapter.in.web.dto;

import com.businessbook.backend.domain.organization.model.Organization;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;
import lombok.extern.jackson.Jacksonized;

@Data
@SuperBuilder
@Jacksonized
@EqualsAndHashCode(callSuper = true)
public class AdminOrganization extends Organization {
    private String ownerEmail;
    private String ownerName;
    private int reviewCount;
    private double averageRating;
    private int viewsThisMonth;
}
