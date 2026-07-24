package com.businessbook.backend.adapter.out.persistence.verification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * R2DBC entity for verification_document table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("verification_document")
public class VerificationDocumentEntity {

    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    @Column("document_type")
    private String documentType;

    @Column("document_number")
    private String documentNumber;

    @Column("file_url")
    private String fileUrl;

    @Column("file_name")
    private String fileName;

    @Column("issue_date")
    private LocalDate issueDate;

    @Column("expiry_date")
    private LocalDate expiryDate;

    @Column("issuing_authority")
    private String issuingAuthority;

    private String status;
    private String notes;

    @Column("uploaded_by")
    private UUID uploadedBy;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
