package com.example.psa.dto.response.document;

import com.example.psa.entity.Document;
import com.example.psa.enums.DocumentType;

import java.time.LocalDate;
import java.util.UUID;

public record DocumentResponse(
        UUID id,
        DocumentType type,
        String fileName,
        Long sizeBytes,
        LocalDate uploadedAt,
        LocalDate expiresAt
) {
    public static DocumentResponse from(Document d) {
        return new DocumentResponse(
                d.getId(),
                d.getType(),
                d.getFileName(),
                d.getSizeBytes(),
                d.getUploadedAt(),
                d.getExpiresAt()
        );
    }
}
