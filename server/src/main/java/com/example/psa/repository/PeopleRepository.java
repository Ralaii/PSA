package com.example.psa.repository;

import com.example.psa.entity.People;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PeopleRepository extends JpaRepository<People, UUID> {
    boolean existsByEmail(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
    boolean existsByEmailIgnoreCase(String email);
}
