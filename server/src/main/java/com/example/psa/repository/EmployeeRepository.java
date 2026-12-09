package com.example.psa.repository;

import com.example.psa.dto.response.employee.EmployeeListResponse;
import com.example.psa.dto.response.search.EmployeeSearchResponse;
import com.example.psa.entity.Employee;
import com.example.psa.enums.EmploymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    @Query("""
        select concat(per.firstName, ' ', per.lastName)
        from Employee e
        join e.people per
        join User u on u.people.id = per.id
        where u.id = :userId
    """)
    Optional<String> findEmployeeNameByUserId(@Param("userId") UUID userId);

    // the employee record of a signed-in account (users.people_id = employees.people_id)
    @Query("""
        select e.id
        from Employee e
        join User u on u.people.id = e.people.id
        where u.id = :userId
    """)
    Optional<UUID> findEmployeeIdByUserId(@Param("userId") UUID userId);

    @EntityGraph(attributePaths = {
            "people", "position", "branch",
            "projectAssignments", "projectAssignments.project"
    })
    Optional<Employee> findDetailsById(UUID id);

    /**
     * Employees page, with or without a search. pattern comes from LikePattern.contains
     * ("" = no search); status null = any status.
     */
    @Query(value = """
        select new com.example.psa.dto.response.employee.EmployeeListResponse(
            e.id, e.employeeNumber,
            p.firstName, p.lastName, p.middleName,
            p.email, pos.name, e.department, p.phoneNum, e.status)
        from Employee e
        join e.people p
        left join e.position pos
        where (:status is null or e.status = :status)
          and (:pattern = ''
               or lower(concat(p.firstName, ' ', p.lastName)) like :pattern escape '!'
               or lower(e.employeeNumber) like :pattern escape '!'
               or lower(p.email) like :pattern escape '!'
               or lower(pos.name) like :pattern escape '!')
        """,
            countQuery = """
        select count(e)
        from Employee e
        join e.people p
        left join e.position pos
        where (:status is null or e.status = :status)
          and (:pattern = ''
               or lower(concat(p.firstName, ' ', p.lastName)) like :pattern escape '!'
               or lower(e.employeeNumber) like :pattern escape '!'
               or lower(p.email) like :pattern escape '!'
               or lower(pos.name) like :pattern escape '!')
        """)
    Page<EmployeeListResponse> findEmployeeList(@Param("pattern") String pattern,
                                                @Param("status") EmploymentStatus status,
                                                Pageable pageable);

    boolean existsByEmployeeNumber(String employeeNumber);

    /** Employee numbers starting with a prefix, e.g. "SR-2025-", to find the next in sequence. */
    @Query("select e.employeeNumber from Employee e where e.employeeNumber like :prefix")
    List<String> findNumbersLike(@Param("prefix") String prefix);

    /** Global search: exact employee number first, then name prefix matches, then the rest. */
    @Query("""
        select new com.example.psa.dto.response.search.EmployeeSearchResponse(
            e.id, e.employeeNumber, concat(per.firstName, ' ', per.lastName), per.email, pos.name
        )
        from Employee e
        join e.people per
        left join e.position pos
        where lower(concat(per.firstName, ' ', per.lastName)) like :pattern escape '!'
           or lower(e.employeeNumber) like :pattern escape '!'
           or lower(per.email) like :pattern escape '!'
           or lower(pos.name) like :pattern escape '!'
        order by
            case when lower(e.employeeNumber) = :term then 0
                 when lower(per.lastName) like :prefix escape '!'
                   or lower(per.firstName) like :prefix escape '!' then 1
                 else 2 end,
            per.lastName, per.firstName
    """)
    List<EmployeeSearchResponse> search(@Param("term") String term,
                                        @Param("pattern") String pattern,
                                        @Param("prefix") String prefix,
                                        Pageable pageable);

    Optional<Employee> findByEmployeeNumber(String employeeNumber);

    boolean existsByPeopleId(UUID peopleId);
}