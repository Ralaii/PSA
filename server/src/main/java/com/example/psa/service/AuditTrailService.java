package com.example.psa.service;

import com.example.psa.dto.response.audit.ActorInfo;
import com.example.psa.dto.response.audit.AuditLogResponse;
import com.example.psa.dto.response.audit.IdLabel;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.entity.AuditLogs;
import com.example.psa.repository.AuditLogRepository;
import com.example.psa.repository.projection.AuditLogSpecs;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reads the audit log for Settings > Audit trail. Writing stays in AuditService. */
@Service
@RequiredArgsConstructor
public class AuditTrailService {
    /** Dates in the filter are office days. */
    static final ZoneId OFFICE_ZONE = ZoneId.of("Asia/Manila");
    static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<AuditLogResponse> list(String action, String entityType, String user,
                                               LocalDate from, LocalDate to, int page, int size) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("The end date is before the start date.");
        }
        Instant fromTs = from == null ? null : from.atStartOfDay(OFFICE_ZONE).toInstant();
        Instant toTs = to == null ? null : to.plusDays(1).atStartOfDay(OFFICE_ZONE).toInstant();

        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AuditLogs> logs = auditLogRepository.findAll(
                AuditLogSpecs.filter(action, entityType, user, fromTs, toTs), pageable);

        Map<UUID, ActorInfo> actors = actors(logs.getContent());
        Map<UUID, String> targets = new HashMap<>();
        targets.putAll(labels(logs.getContent(), Set.of("EMPLOYEE", "COE"), AuditLogs::getEntity_id,
                auditLogRepository::findEmployeeLabels));
        targets.putAll(labels(logs.getContent(), Set.of("DOCUMENT"), AuditLogs::getEntity_id,
                auditLogRepository::findDocumentLabels));
        targets.putAll(labels(logs.getContent(), Set.of("POSITION"), AuditLogs::getEntity_id,
                auditLogRepository::findPositionLabels));
<<<<<<< HEAD
        targets.putAll(labels(logs.getContent(), Set.of("BRANCH"), AuditLogs::getEntity_id,
                auditLogRepository::findBranchLabels));
=======
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
        targets.putAll(labels(logs.getContent(), Set.of("APPLICATION"), AuditLogs::getEntity_id,
                auditLogRepository::findApplicationLabels));
        targets.putAll(labels(logs.getContent(), Set.of("ACCOUNT"), AuditLogs::getEntity_id,
                auditLogRepository::findAccountLabels));

        return PageResponse.from(logs.map(a -> new AuditLogResponse(
                a.getId(),
                a.getCreatedAt(),
                a.getAction(),
                a.getEntityType(),
                a.getEntity_id(),
                a.getEntity_id() == null ? null : targets.get(a.getEntity_id()),
                // the account's current username; the stored one is the fallback for deleted users
                Optional.ofNullable(actors.get(a.getActorUserId())).map(ActorInfo::username)
                        .orElse(a.getActorUsername()),
                Optional.ofNullable(actors.get(a.getActorUserId())).map(ActorInfo::displayName)
                        .orElse(null),
                a.getIpAddress(),
                a.getChanges()
        )));
    }

    private Map<UUID, ActorInfo> actors(List<AuditLogs> rows) {
        Set<UUID> ids = rows.stream()
                .map(AuditLogs::getActorUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) return new HashMap<>(); // HashMap: get(null) is allowed, Map.of() throws
        return auditLogRepository.findActors(ids).stream()
                .collect(Collectors.toMap(ActorInfo::id, Function.identity()));
    }

    /** Looks up labels for the ids of rows whose entity type is in `types`. */
    private static Map<UUID, String> labels(List<AuditLogs> rows, Set<String> types,
                                            Function<AuditLogs, UUID> idOf,
                                            Function<Collection<UUID>, List<IdLabel>> lookup) {
        Set<UUID> ids = rows.stream()
                .filter(a -> types.contains(a.getEntityType()))
                .map(idOf)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) return Map.of();
        return lookup.apply(ids).stream()
                .collect(Collectors.toMap(IdLabel::id, IdLabel::label, (a, b) -> a));
    }
}
