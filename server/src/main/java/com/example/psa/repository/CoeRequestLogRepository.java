package com.example.psa.repository;

import com.example.psa.entity.CoeRequestLog;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CoeRequestLogRepository extends JpaRepository<CoeRequestLog, UUID> {
    @EntityGraph(attributePaths = {"loggedBy", "loggedBy.people"})
    List<CoeRequestLog> findByEmployeeIdAndDeletedAtIsNullOrderByRequestedOnDescCreatedAtDesc(UUID employeeId);

    /** Only entries still in use count: a deleted entry frees its COE no. */
    boolean existsByCoeNumberIgnoreCaseAndDeletedAtIsNull(String coeNumber);

    boolean existsByReferenceNumberIgnoreCaseAndDeletedAtIsNull(String referenceNumber);

    // The search shared by both queries below. `pattern` from LikePattern.contains ("" = all).
    // deleted: false = entries in use, true = deleted ones. withPdf: only entries with a saved PDF.
    String WHERE = """
        where ((:deleted = false and r.deletedAt is null) or (:deleted = true and r.deletedAt is not null))
          and (:withPdf = false or exists (select 1 from CoeRequestPdf f where f.coeRequestId = r.id))
          and (:pattern = ''
           or lower(concat(p.firstName, ' ', p.lastName)) like :pattern escape '!'
           or lower(e.employeeNumber) like :pattern escape '!'
           or lower(r.referenceNumber) like :pattern escape '!'
           or lower(r.coeNumber) like :pattern escape '!'
           or lower(coalesce(r.purpose, '')) like :pattern escape '!')
        """;

    /** Newest first; deleted entries are listed by when they were deleted. */
    @EntityGraph(attributePaths = {"employee", "employee.people", "loggedBy", "loggedBy.people", "deletedBy", "deletedBy.people"})
    @Query(value = "select r from CoeRequestLog r join r.employee e join e.people p " + WHERE
            + " order by r.deletedAt desc nulls last, r.requestedOn desc, r.createdAt desc",
            countQuery = "select count(r) from CoeRequestLog r join r.employee e join e.people p " + WHERE)
    Page<CoeRequestLog> search(@Param("pattern") String pattern,
                               @Param("deleted") boolean deleted,
                               @Param("withPdf") boolean withPdf,
                               Pageable pageable);
}
