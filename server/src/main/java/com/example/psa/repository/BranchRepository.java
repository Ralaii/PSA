package com.example.psa.repository;

import com.example.psa.dto.response.branch.BranchRow;
import com.example.psa.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    Optional<Branch> findByIdAndActiveTrue(UUID id);
    List<Branch> findByActiveTrueOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    /** Every branch with how much uses it: active ones first, then by name. */
    @Query("""
        select new com.example.psa.dto.response.branch.BranchRow(
            b.id, b.name, b.location, b.active,
            (select count(e) from Employee e where e.branch = b),
            (select count(j) from JobPosting j where j.branch = b))
        from Branch b
        order by b.active desc, lower(b.name)
    """)
    List<BranchRow> findMasterlist();

    @Query("""
        select new com.example.psa.dto.response.branch.BranchRow(
            b.id, b.name, b.location, b.active,
            (select count(e) from Employee e where e.branch = b),
            (select count(j) from JobPosting j where j.branch = b))
        from Branch b
        where b.id = :id
    """)
    Optional<BranchRow> findRow(@Param("id") UUID id);
}
