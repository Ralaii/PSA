package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditDiff;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.UpdateEmployeeRequest;
import com.example.psa.dto.response.employee.EmployeeEditResponse;
import com.example.psa.entity.Branch;
import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.PeopleRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeUpdateService {
    /** Government IDs: the audit log records that they changed, not their values. */
    private static final Set<String> MASKED_FIELDS =
            Set.of("pagibigNum", "philhealthNum", "philsysNum", "tinNum");

    private final EmployeeRepository employeeRepository;
    private final PeopleRepository peopleRepository;
    private final BranchService branchService;
    private final AuditService auditService;
    private final RedisCache redisCache;

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public EmployeeEditResponse updateEmployee(UUID actorUserId, UUID id, UpdateEmployeeRequest req) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));
        EmployeeEditResponse before = EmployeeEditResponse.from(e);

        applyEmail(e.getPeople(), req);
        applyBranch(e, req);
        req.applyTo(e);

        EmployeeEditResponse after = EmployeeEditResponse.from(e);
        Map<String, Object> changes = AuditDiff.between(before, after, MASKED_FIELDS);
        if (!changes.isEmpty()) {
            auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "EMPLOYEE", e.getId(), changes));
            redisCache.evictAllAfterCommit("employee", "employeeList", "projectDetail");
<<<<<<< HEAD
            // Settings › Masterlist counts employees per branch and per position
            if (changes.containsKey("branchId")) redisCache.evictAllAfterCommit("branchMasterlist");
            if (changes.containsKey("position")) redisCache.evictAllAfterCommit("positionMasterlist");
=======
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
        }
        return after;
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

        e.setBranch(branchService.getActiveBranch(req.branchId()));
    }
}
