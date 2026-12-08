package com.example.psa.dto.response.contract;

import com.example.psa.entity.Document;

import java.time.LocalDate;
import java.util.UUID;

/** A scanned/signed contract PDF on an employee's record (a document of type CONTRACT). */
public record ContractFileResponse(
        UUID id,
        String fileName,
        Long sizeBytes,
        LocalDate uploadedAt
) {
    public static ContractFileResponse from(Document d) {
        return new ContractFileResponse(d.getId(), d.getFileName(), d.getSizeBytes(), d.getUploadedAt());
    }
}
