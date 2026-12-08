package com.example.psa.repository;

import com.example.psa.dto.response.position.PositionRow;
import com.example.psa.entity.Position;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PositionRepository extends JpaRepository<Position, UUID> {
    Optional<Position> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    @Query("""
        select new com.example.psa.dto.response.position.PositionRow(
            p.id, p.name,
            (select count(e) from Employee e where e.position = p),
            (select count(c) from EmploymentContract c where c.position = p),
            (select count(j) from JobPosting j where j.position = p))
        from Position p
        order by lower(p.name)
    """)
    List<PositionRow> findMasterlist();

    @Query("""
        select new com.example.psa.dto.response.position.PositionRow(
            p.id, p.name,
            (select count(e) from Employee e where e.position = p),
            (select count(c) from EmploymentContract c where c.position = p),
            (select count(j) from JobPosting j where j.position = p))
        from Position p
        where p.id = :id
    """)
    Optional<PositionRow> findRow(@Param("id") UUID id);
}
