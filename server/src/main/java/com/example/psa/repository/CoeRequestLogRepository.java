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
    List<CoeRequestLog> findByEmployeeIdOrderByRequestedOnDescCreatedAtDesc(UUID employeeId);

    boolean existsByCoeNumberIgnoreCase(String coeNumber);

    /** Every logged request, newest first; `pattern` from LikePattern.contains ("" = all). */
    @EntityGraph(attributePaths = {"employee", "employee.people", "loggedBy", "loggedBy.people"})
    @Query(value = """
        select r from CoeRequestLog r
        join r.employee e
        join e.people p
        where :pattern = ''
           or lower(concat(p.firstName, ' ', p.lastName)) like :pattern escape '!'
           or lower(e.employeeNumber) like :pattern escape '!'
           or lower(r.referenceNumber) like :pattern escape '!'
           or lower(r.coeNumber) like :pattern escape '!'
           or lower(coalesce(r.purpose, '')) like :pattern escape '!'
        order by r.requestedOn desc, r.createdAt desc
        """,
            countQuery = """
        select count(r) from CoeRequestLog r
        join r.employee e
        join e.people p
        where :pattern = ''
           or lower(concat(p.firstName, ' ', p.lastName)) like :pattern escape '!'
           or lower(e.employeeNumber) like :pattern escape '!'
           or lower(r.referenceNumber) like :pattern escape '!'
           or lower(r.coeNumber) like :pattern escape '!'
           or lower(coalesce(r.purpose, '')) like :pattern escape '!'
        """)
    Page<CoeRequestLog> search(@Param("pattern") String pattern, Pageable pageable);
}
