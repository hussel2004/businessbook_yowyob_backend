package com.businessbook.backend.adapter.in.web.dto;

import java.util.UUID;
import java.util.List;

public record CategoryResponse(
        UUID id,
        UUID parentId,
        String code,
        String name,
        String slug,
        String description,
        String icon,
        String color,
        String imageUrl,
        Integer level,
        Integer organizationCount,
        Boolean hasChildren,
        List<CategoryResponse> children) {
}
