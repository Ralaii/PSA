package com.example.psa.dto.response.document;

import com.example.psa.enums.DocumentType;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record FileRowResponse(
        UUID id,
        String fileName,
        DocumentType type,
        Long sizeBytes,
        LocalDate uploadedAt,
        LocalDate expiresAt,
        String ownerName,
        /* null when the owner isn't an employee (e.g. an applicant) */
        UUID employeeId,
        String employeeNumber,
        /* Files › Contracts only: the date that decides its status, and where it came from:
           "CONTRACT" (the attached contract's end, with extensions) or "FILE" (the "Expires on" typed at upload) */
        LocalDate endsOn,
        String endsFrom
) {
    public FileRowResponse endingOn(LocalDate date, String source) {
        return new FileRowResponse(id, fileName, type, sizeBytes, uploadedAt, expiresAt, ownerName,
                employeeId, employeeNumber, date, source);
    }

    public static FileRowResponse from(FileRow r) {
        String owner = Stream.of(r.ownerFirstName(), r.ownerLastName())
                .filter(Objects::nonNull).map(String::trim)
                .filter(s -> !s.isEmpty() && !s.equals("-"))
                .collect(Collectors.joining(" "));
        return new FileRowResponse(r.id(), r.fileName(), r.type(), r.sizeBytes(), r.uploadedAt(),
                r.expiresAt(), owner.isEmpty() ? null : owner, r.employeeId(), r.employeeNumber(), null, null);
    }
}
