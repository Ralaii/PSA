package com.example.psa.repository;

import com.example.psa.entity.AuditLogs;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLogs, UUID> {
}
