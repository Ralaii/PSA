package com.example.psa.repository;

import com.example.psa.entity.EmployeeEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmployeeEvaluationRepository extends JpaRepository<EmployeeEvaluation, UUID> {
    List<EmployeeEvaluation> findByEmployeeIdOrderByPeriodEndDesc(UUID employeeId);
    List<EmployeeEvaluation> findByEmployeePeopleIdOrderByPeriodEndDesc(UUID peopleId);
}