package com.example.psa.dto.response.document;

import com.example.psa.enums.DocumentType;

import java.time.LocalDate;
import java.util.UUID;

/** Query result for the Files page; see FileRowResponse. */
public record FileRow(
        UUID id,
        String fileName,
        DocumentType type,
        Long sizeBytes,
        LocalDate uploadedAt,
        LocalDate expiresAt,
        String ownerFirstName,
        String ownerLastName,
        UUID employeeId,
        String employeeNumber
) {}
