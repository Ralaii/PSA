package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.CreateEmployeeRequest;
import com.example.psa.dto.response.employee.EmployeeEditResponse;
import com.example.psa.entity.Employee;
import com.example.psa.entity.EmploymentContract;
import com.example.psa.entity.People;
import com.example.psa.entity.Position;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.EmploymentContractRepository;
import com.example.psa.repository.PeopleRepository;
import com.example.psa.repository.PositionRepository;
import com.example.psa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeCreateService {
    private final EmployeeRepository employeeRepository;
    private final PeopleRepository peopleRepository;
    private final PositionRepository positionRepository;
    private final EmploymentContractRepository contractRepository;
    private final UserRepository userRepository;
    private final BranchService branchService;
    private final AuditService auditService;
    private final RedisCache redisCache;

    /**
     * Creates the person, their employee record and their first contract in one transaction.
     * created_by/created_at on the employee are filled by JPA auditing; the audit log gets a CREATE entry.
     */
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public EmployeeEditResponse createEmployee(UUID actorUserId, CreateEmployeeRequest req) {
        String employeeNumber = req.normalizedEmployeeNumber();
        if (employeeRepository.existsByEmployeeNumber(employeeNumber)) {
            throw new DuplicateResourceException("Employee number already exists.");
        }
        // An HR/Admin account with this email and no employee record yet: the employee joins that
        // person, so the account's My Profile shows it. Any other existing email is a duplicate.
        String email = req.normalizedEmail();
        People existing = null;
        if (email != null && peopleRepository.existsByEmailIgnoreCase(email)) {
            existing = peopleRepository.findFirstByEmailIgnoreCase(email)
                    .filter(p -> userRepository.existsByPeopleId(p.getId())
                            && !employeeRepository.existsByPeopleId(p.getId()))
                    .orElseThrow(() -> new DuplicateResourceException("Email already exists."));
        }

        Position position = positionRepository.findById(req.positionId())
                .orElseThrow(() -> new ResourceNotFoundException("Position not found."));

        People person = peopleRepository.save(existing != null ? req.copyInto(existing) : req.toPeople());

        Employee e = new Employee();
        e.setPeople(person);
        req.applyTo(e);
        e.setPosition(position);
        e.setStatus(EmploymentStatus.EMPLOYED);
        e.setContractStartDate(req.effectiveContractStart());
        e.setContractEndDate(req.contractEndDate());
        if (req.branchId() != null) {
            e.setBranch(branchService.getActiveBranch(req.branchId()));
        }
        employeeRepository.save(e);

        EmploymentContract contract = new EmploymentContract();
        contract.setEmployee(e);
        contract.setPosition(position);
        contract.setEmploymentCategory(e.getEmploymentCategory());
        contract.setStartDate(req.effectiveContractStart());
        contract.setEndDate(req.contractEndDate());
        contract.setCreatedBy(userRepository.getReferenceById(actorUserId));
        contractRepository.save(contract);

        auditService.log(actorUserId,
                new AuditEntry(AuditAction.CREATE, "EMPLOYEE", e.getId(), createdSummary(e, contract)));

        // new employee + contract: both masterlists count them
        redisCache.evictAllAfterCommit("employee", "employeeList", "branchMasterlist", "positionMasterlist");
        return EmployeeEditResponse.from(e);
    }

    private static Map<String, Object> createdSummary(Employee e, EmploymentContract c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("employeeNumber", e.getEmployeeNumber());
        m.put("name", e.getPeople().getFirstName() + " " + e.getPeople().getLastName());
        m.put("position", e.getPosition().getName());
        m.put("branch", e.getBranch() == null ? null : e.getBranch().getName());
        m.put("hireDate", e.getHireDate().toString());
        m.put("contractStart", c.getStartDate().toString());
        m.put("contractEnd", c.getEndDate() == null ? null : c.getEndDate().toString());
        return m;
    }
}
