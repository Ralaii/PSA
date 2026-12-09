package com.example.psa.repository;

import com.example.psa.entity.EmployeeNumberHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmployeeNumberHistoryRepository extends JpaRepository<EmployeeNumberHistory, UUID> {
    @EntityGraph(attributePaths = {"changedBy", "changedBy.people"})
    List<EmployeeNumberHistory> findByEmployeeIdOrderByChangedAtDesc(UUID employeeId);
}
