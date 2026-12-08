package com.example.psa.repository.projection;

import com.example.psa.entity.AuditLogs;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class AuditLogSpecs {
    private AuditLogSpecs() {}

    /** Every argument is optional. `to` is exclusive. */
    public static Specification<AuditLogs> filter(String action, String entityType, String user,
                                                  Instant from, Instant to) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (action != null && !action.isBlank()) ps.add(cb.equal(root.get("action"), action));
            if (entityType != null && !entityType.isBlank()) ps.add(cb.equal(root.get("entityType"), entityType));
            if (user != null && !user.isBlank()) {
                ps.add(cb.like(cb.lower(root.get("actorUsername")), "%" + user.trim().toLowerCase() + "%"));
            }
            if (from != null) ps.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) ps.add(cb.lessThan(root.get("createdAt"), to));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
