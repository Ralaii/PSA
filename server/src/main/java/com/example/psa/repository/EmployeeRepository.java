package com.example.psa.repository;

import com.example.psa.dto.response.employee.EmployeeListResponse;
import com.example.psa.dto.response.search.EmployeeSearchResponse;
import com.example.psa.entity.Employee;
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

    @EntityGraph(attributePaths = {
            "people", "position", "branch",
            "projectAssignments", "projectAssignments.project"
    })
    Optional<Employee> findDetailsById(UUID id);

    @Query(value = """
        select new com.example.psa.dto.response.employee.EmployeeListResponse(
            e.id, e.employeeNumber,
            p.firstName, p.lastName, p.middleName,
            p.email, pos.name, e.department, p.phoneNum)
        from Employee e
        join e.people p
        left join e.position pos
        """,
            countQuery = "select count(e) from Employee e")
    Page<EmployeeListResponse> findAllEmployeeList(Pageable pageable);

    boolean existsByEmployeeNumber(String employeeNumber);

    @Query("""
        select new com.example.psa.dto.response.search.EmployeeSearchResponse(
            e.id, e.employeeNumber, concat(per.firstName, ' ', per.lastName), per.email, pos.name
        )
        from Employee e
        join e.people per
        left join e.position pos
        where lower(concat(per.firstName, ' ', per.lastName)) like lower(concat('%', :q, '%'))
           or lower(e.employeeNumber) like lower(concat('%', :q, '%'))
           or lower(per.email) like lower(concat('%', :q, '%'))
           or lower(pos.name) like lower(concat('%', :q, '%'))
    """)
    List<EmployeeSearchResponse> search(@Param("q") String q, Pageable pageable);

    @Query(value = """
        select e
        from Employee e
        join fetch e.people per
        left join fetch e.position
        where lower(concat(per.firstName, ' ', per.lastName)) like lower(concat('%', :q, '%'))
           or lower(e.employeeNumber) like lower(concat('%', :q, '%'))
           or lower(per.email) like lower(concat('%', :q, '%'))
        """,
            countQuery = """
        select count(e)
        from Employee e
        join e.people per
        where lower(concat(per.firstName, ' ', per.lastName)) like lower(concat('%', :q, '%'))
           or lower(e.employeeNumber) like lower(concat('%', :q, '%'))
           or lower(per.email) like lower(concat('%', :q, '%'))
        """)
    Page<Employee> searchPage(@Param("q") String q, Pageable pageable);

    Optional<Employee> findByEmployeeNumber(String employeeNumber);
}