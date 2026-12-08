package com.example.psa.dto.response.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        Instant createdAt,
        String action,
        String entityType,
        UUID entityId,
        /* e.g. "E-001 · Juan Dela Cruz" or a file name; null when the record is gone */
        String target,
        String actorUsername,
        String actorName,
        String ipAddress,
        Map<String, Object> changes
) {}
