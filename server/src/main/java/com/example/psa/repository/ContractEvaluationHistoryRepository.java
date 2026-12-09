package com.example.psa.repository;

import com.example.psa.entity.ContractEvaluationHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContractEvaluationHistoryRepository extends JpaRepository<ContractEvaluationHistory, UUID> {
    @EntityGraph(attributePaths = {"changedBy", "changedBy.people"})
    List<ContractEvaluationHistory> findByContractIdOrderByChangedAtDesc(UUID contractId);
}
