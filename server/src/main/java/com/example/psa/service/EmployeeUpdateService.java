package com.example.psa.service;

import com.example.psa.dto.request.UpdateEmployeeRequest;
import com.example.psa.dto.response.employee.EmployeeEditResponse;
import com.example.psa.entity.Branch;
import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.BranchRepository;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.PeopleRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeUpdateService {
    private final EmployeeRepository employeeRepository;
    private final BranchRepository branchRepository;
    private final PeopleRepository peopleRepository;
    private final RedisCache redisCache;

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public EmployeeEditResponse updateEmployee(UUID id, UpdateEmployeeRequest req) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));

        applyEmail(e.getPeople(), req);
        applyBranch(e, req);
        req.applyTo(e);

        redisCache.evictAllAfterCommit("employee", "employeeList", "projectDetail");
        return EmployeeEditResponse.from(e);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('HR', 'ADMIN')")
    public EmployeeEditResponse getEmployeeForEdit(UUID id) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        return EmployeeEditResponse.from(e);
    }

    private void applyEmail(People p, UpdateEmployeeRequest req) {
        if (req.email() == null) return;

        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (email.equalsIgnoreCase(p.getEmail())) return;

        if (peopleRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already exists.");
        }
        p.setEmail(email);
    }

    private void applyBranch(Employee e, UpdateEmployeeRequest req) {
        if (req.branchId() == null) return;

        Branch current = e.getBranch();
        if (current != null && current.getId().equals(req.branchId())) return;

        Branch branch = branchRepository.findById(req.branchId())
                .orElseThrow(() -> new EntityNotFoundException("Branch not found."));
        if (!Boolean.TRUE.equals(branch.getActive())) {
            throw new IllegalArgumentException("Branch is inactive.");
        }
        e.setBranch(branch);
    }
}