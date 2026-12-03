package com.example.psa.service;

import com.example.psa.dto.request.UpdateEmployeeRequest;
import com.example.psa.dto.response.employee.UpdateEmployeeResponse;
import com.example.psa.entity.Employee;
import com.example.psa.entity.Position;
import com.example.psa.entity.People;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.repository.EmployeePositionRepository;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.PeopleRepository;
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
    private final PeopleRepository peopleRepository;

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public UpdateEmployeeResponse updateEmployee(UUID id, UpdateEmployeeRequest req) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));



        applyUniqueFields(e, req);
        applyPosition(e, req);
        req.applyTo(e);

        redisCache.evictAllAfterCommit("employee", "employeeList", "projectDetail");
        return UpdateEmployeeResponse.from(e);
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
            People p = e.getPeople();
            if (!email.equalsIgnoreCase(p.getEmail())
                    && peopleRepository.existsByEmail(email)) {
                throw new DuplicateResourceException("Email already exists.");
            }
            p.setEmail(email);
        }
    }

    private void applyPosition(Employee e, UpdateEmployeeRequest req) {
        if (req.positionId() == null) return;

        Position position = employeePositionRepository.findById(req.positionId())
                .orElseThrow(() -> new EntityNotFoundException("Employee position not found."));
        e.setPosition(position);
    }
}