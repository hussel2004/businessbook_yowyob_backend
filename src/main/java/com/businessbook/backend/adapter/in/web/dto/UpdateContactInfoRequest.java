package com.businessbook.backend.adapter.in.web.dto;

public record UpdateContactInfoRequest(
                String contactType,
                String label,
                String value,
                Boolean isPrimary,
                Boolean isPublic,
                Integer displayOrder) {
}
