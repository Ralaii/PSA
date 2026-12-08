package com.example.psa.audit;

import java.util.Map;
import java.util.UUID;

public record AuditEntry(AuditAction action, String entityType, UUID entityId,
                         Map<String, Object> changes) {
    public static AuditEntry of(AuditAction action, String entityType, UUID entityId) {
        return new AuditEntry(action, entityType, entityId, null);
    }
}
