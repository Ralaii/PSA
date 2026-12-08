package com.example.psa.dto.response.trash;

import com.example.psa.enums.DocumentType;

import java.time.Instant;
import java.util.UUID;

/** Query result for the Trash list; TrashService turns it into a TrashedDocumentResponse. */
public record TrashedDocumentRow(
        UUID id,
        String fileName,
        DocumentType type,
        Long sizeBytes,
        Instant deletedAt,
        String ownerFirstName,
        String ownerLastName,
        String deletedBy
) {}
