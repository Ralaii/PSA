package com.example.psa.repository;

import com.example.psa.entity.EmploymentContract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EmploymentContractRepository extends JpaRepository<EmploymentContract, UUID> {
}
