package com.example.psa.repository;

import com.example.psa.entity.ProjectAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProjectAssignmentRepository extends JpaRepository<ProjectAssignment, UUID> {
    Optional<ProjectAssignment> findByIdAndProjectId(UUID uuid, UUID projectId);

    boolean existsByEmployeeIdAndProjectId(UUID employeeId, UUID projectId);
}
