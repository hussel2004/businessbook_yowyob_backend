package com.businessbook.backend.adapter.in.web.dto;

public record CreateContactInfoRequest(
                String contactType,
                String label,
                String value,
                Boolean isPrimary,
                Boolean isPublic) {
}
