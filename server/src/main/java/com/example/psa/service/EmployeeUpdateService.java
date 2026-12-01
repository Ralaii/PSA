package com.example.psa.service;

import com.example.psa.dto.request.UpdateEmployeeRequest;
import com.example.psa.dto.response.employee.UpdateEmployeeResponse;
import com.example.psa.entity.Employee;
import com.example.psa.entity.EmployeePosition;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.repository.EmployeePositionRepository;
import com.example.psa.repository.EmployeeRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeUpdateService {
    private final EmployeeRepository employeeRepository;
    private final EmployeePositionRepository employeePositionRepository;
    private final RedisCache redisCache;

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public UpdateEmployeeResponse updateEmployee(UUID id, UpdateEmployeeRequest req) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));

        applyUniqueFields(employee, req);
        applyPosition(employee, req);
        req.applyTo(employee);

        redisCache.evictAllAfterCommit("employee", "employeeList", "projectDetail");
        return UpdateEmployeeResponse.from(employee);
    }

    private void applyUniqueFields(Employee e, UpdateEmployeeRequest req) {
        if (req.employeeNum() != null) {
            String number = req.employeeNum().trim();
            if (!number.equals(e.getEmployeeNumber())
                    && employeeRepository.existsByEmployeeNumber(number)) {
                throw new DuplicateResourceException("Employee number already exists.");
            }
            e.setEmployeeNumber(number);
        }

        if (req.email() != null) {
            String email = req.email().trim();
            if (!email.equals(e.getEmail())
                    && employeeRepository.existsByEmail(email)) {
                throw new DuplicateResourceException("Email already exists.");
            }
            e.setEmail(email);
        }
    }

    private void applyPosition(Employee e, UpdateEmployeeRequest req) {
        if (req.positionId() == null) return;

        EmployeePosition position = employeePositionRepository.findById(req.positionId())
                .orElseThrow(() -> new EntityNotFoundException("Employee position not found."));
        e.setPosition(position);
    }
}