package com.example.psa.repository;

import com.example.psa.entity.People;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

import java.util.UUID;

public interface PeopleRepository extends JpaRepository<People, UUID> {
    boolean existsByEmail(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
    boolean existsByEmailIgnoreCase(String email);

    Optional<People> findFirstByEmailIgnoreCase(String email);

    /** Is this person used by anything besides their own account (employee record, application, files)? */
    @Query(value = """
        select exists(select 1 from employees    where people_id = :id)
            or exists(select 1 from applications where people_id = :id)
            or exists(select 1 from documents    where people_id = :id)
        """, nativeQuery = true)
    boolean isReferencedOutsideAccount(@Param("id") UUID id);
}
