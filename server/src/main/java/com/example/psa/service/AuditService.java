package com.example.psa.service;

import com.example.psa.audit.AuditEntry;
import com.example.psa.entity.AuditLogs;
import com.example.psa.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void log(UUID actorUserId, AuditEntry e) {
        AuditLogs a = new AuditLogs();
        a.setActorUserId(actorUserId);
        a.setActorUsername(currentUserName());
        a.setAction(e.action().name());
        a.setEntityType(e.entityType());
        a.setEntity_id(e.entityId());
        a.setChanges(e.changes());
        a.setIpAddress(currentIp());
        auditLogRepository.save(a);
    }

    private String currentUserName() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth !=null ? auth.getName() : null;
    }

    private String currentIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes sra) {
            return sra.getRequest().getRemoteAddr();
        }
        return null;
    }
}
