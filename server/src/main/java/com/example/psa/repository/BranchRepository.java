package com.example.psa.repository;

import com.example.psa.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    Optional<Branch> findByIdAndActiveTrue(UUID id);
    List<Branch> findByActiveTrueOrderByNameAsc();
}
