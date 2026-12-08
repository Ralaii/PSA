package com.example.psa.repository;

import com.example.psa.dto.response.dashboard.EmployeeCounts;
import com.example.psa.dto.response.dashboard.FileTotals;
import com.example.psa.dto.response.dashboard.ContractEndingRow;
import com.example.psa.dto.response.dashboard.TenureRow;
import com.example.psa.entity.Employee;
import com.example.psa.enums.EmploymentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Read-only aggregates for the Dashboard. "separated" is the set of statuses that no
 * longer count as personnel (see EmploymentStatus#isSeparated); it must not be empty.
 */
public interface DashboardRepository extends Repository<Employee, UUID> {

    /**
     * Personnel, contracts in effect today (started or no start recorded, not yet ended or
     * open-ended) and fixed-term contracts ending on or before :until, in one pass.
     */
    @Query("""
        select new com.example.psa.dto.response.dashboard.EmployeeCounts(
            count(e),
            count(case when (e.contractStartDate is null or e.contractStartDate <= :today)
                         and (e.contractEndDate is null or e.contractEndDate >= :today) then 1 end),
            count(case when e.contractEndDate <= :until then 1 end))
        from Employee e
        where e.status not in :separated
    """)
    EmployeeCounts employeeCounts(@Param("separated") Collection<EmploymentStatus> separated,
                                  @Param("today") LocalDate today,
                                  @Param("until") LocalDate until);

    @Query("""
        select new com.example.psa.dto.response.dashboard.TenureRow(
            e.id, e.employeeNumber, p.firstName, p.lastName, pos.name, e.hireDate)
        from Employee e
        join e.people p
        left join e.position pos
        where e.status not in :separated
        order by e.hireDate asc, p.lastName asc
    """)
    List<TenureRow> findLongestServing(@Param("separated") Collection<EmploymentStatus> separated,
                                       Pageable pageable);

    /** Fixed-term contracts of current personnel ending on or before :until, overdue ones first. */
    @Query("""
        select new com.example.psa.dto.response.dashboard.ContractEndingRow(
            e.id, e.employeeNumber, p.firstName, p.lastName, pos.name,
            e.employmentCategory, e.contractEndDate)
        from Employee e
        join e.people p
        left join e.position pos
        where e.status not in :separated
          and e.contractEndDate is not null
          and e.contractEndDate <= :until
        order by e.contractEndDate asc, p.lastName asc
    """)
    List<ContractEndingRow> findContractsEnding(@Param("separated") Collection<EmploymentStatus> separated,
                                                @Param("until") LocalDate until,
                                                Pageable pageable);



    /** COEs are not stored as files; each generated PDF is recorded in the audit log. */
    @Query("""
        select count(a) from AuditLogs a
        where a.action = 'GENERATE' and a.entityType = 'COE'
          and a.createdAt >= :from and a.createdAt < :to
    """)
    long countCoesIssued(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
        select new com.example.psa.dto.response.dashboard.FileTotals(count(d), coalesce(sum(d.sizeBytes), 0L))
        from Document d
        where d.deletedAt is null
    """)
    FileTotals fileTotals();


}
