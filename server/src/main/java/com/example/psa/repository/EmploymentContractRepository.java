package com.example.psa.repository;

import com.example.psa.entity.EmploymentContract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface EmploymentContractRepository extends JpaRepository<EmploymentContract, UUID> {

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
