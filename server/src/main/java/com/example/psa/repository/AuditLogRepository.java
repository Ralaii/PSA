package com.example.psa.repository;

import com.example.psa.dto.response.audit.ActorInfo;
import com.example.psa.dto.response.audit.IdLabel;
import com.example.psa.entity.AuditLogs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLogs, UUID>, JpaSpecificationExecutor<AuditLogs> {

    // ---- labels for Settings > Audit trail, one query per page and type ----

    @Query("""
        select new com.example.psa.dto.response.audit.ActorInfo(u.id, u.username, p.firstName, p.lastName)
        from User u join u.people p
        where u.id in :ids
    """)
    List<ActorInfo> findActors(@Param("ids") Collection<UUID> ids);

    @Query("""
        select new com.example.psa.dto.response.audit.IdLabel(
            e.id, concat(e.employeeNumber, ' · ', p.firstName, ' ', p.lastName))
        from Employee e join e.people p
        where e.id in :ids
    """)
    List<IdLabel> findEmployeeLabels(@Param("ids") Collection<UUID> ids);

    @Query("""
        select new com.example.psa.dto.response.audit.IdLabel(d.id, d.fileName)
        from Document d
        where d.id in :ids
    """)
    List<IdLabel> findDocumentLabels(@Param("ids") Collection<UUID> ids);

    @Query("""
        select new com.example.psa.dto.response.audit.IdLabel(p.id, p.name)
        from Position p
        where p.id in :ids
    """)
    List<IdLabel> findPositionLabels(@Param("ids") Collection<UUID> ids);

    @Query("""
        select new com.example.psa.dto.response.audit.IdLabel(b.id, b.name)
        from Branch b
        where b.id in :ids
    """)
    List<IdLabel> findBranchLabels(@Param("ids") Collection<UUID> ids);

    @Query("""
        select new com.example.psa.dto.response.audit.IdLabel(u.id, u.username)
        from User u
        where u.id in :ids
    """)
    List<IdLabel> findAccountLabels(@Param("ids") Collection<UUID> ids);

    @Query("""
        select new com.example.psa.dto.response.audit.IdLabel(a.id, concat(p.firstName, ' ', p.lastName))
        from Application a join a.people p
        where a.id in :ids
    """)
    List<IdLabel> findApplicationLabels(@Param("ids") Collection<UUID> ids);

    /** Settings > Backup: the most recent backup download. */
    Optional<AuditLogs> findFirstByEntityTypeOrderByCreatedAtDesc(String entityType);

    Optional<AuditLogs> findFirstByEntityTypeAndActionOrderByCreatedAtDesc(String entityType, String action);
}
