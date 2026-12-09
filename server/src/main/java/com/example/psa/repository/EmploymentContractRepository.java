package com.example.psa.repository;

import com.example.psa.entity.EmploymentContract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface EmploymentContractRepository extends JpaRepository<EmploymentContract, UUID> {

    /** The dates of one contract or extension, for length of service. */
    record Period(UUID employeeId, LocalDate startDate, LocalDate endDate) {}

    @Query("select new com.example.psa.repository.EmploymentContractRepository$Period(c.employee.id, c.startDate, c.endDate) from EmploymentContract c where c.employee.id = :employeeId")
    List<Period> findPeriods(@Param("employeeId") UUID employeeId);

    @Query("select new com.example.psa.repository.EmploymentContractRepository$Period(c.employee.id, c.startDate, c.endDate) from EmploymentContract c where c.employee.id in :employeeIds")
    List<Period> findPeriodsFor(@Param("employeeIds") Collection<UUID> employeeIds);

    /** All of one person's contracts and extensions, with what the contract view shows. */
    @Query("""
            select c from EmploymentContract c
            join fetch c.employee e
            join fetch c.position
            left join fetch c.parent
            left join fetch c.document
            where e.id = :employeeId
            """)
    List<EmploymentContract> findForEmployee(@Param("employeeId") UUID employeeId);

    /** Every contract and extension, for the Contracts list (filtered and paged in memory). */
    @Query("""
            select c from EmploymentContract c
            join fetch c.employee e
            join fetch e.people
            join fetch c.position
            left join fetch c.parent
            """)
    List<EmploymentContract> findAllForList();
}
