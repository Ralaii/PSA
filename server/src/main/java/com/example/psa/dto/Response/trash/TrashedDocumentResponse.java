package com.example.psa.dto.response.trash;

import com.example.psa.enums.DocumentType;

import java.time.Instant;
import java.util.UUID;

public record TrashedDocumentResponse(
        UUID id,
        String fileName,
        DocumentType type,
        Long sizeBytes,
        String ownerName,
        /* username of whoever moved it to the Trash */
        String deletedBy,
        Instant deletedAt,
        /* when the nightly job deletes it for good */
        Instant purgeAt
) {}
