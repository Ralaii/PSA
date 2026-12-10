package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.coe.LogCoeRequest;
import com.example.psa.dto.response.coe.CoeRequestLogListItem;
import com.example.psa.dto.response.coe.CoeRequestLogResponse;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.util.LikePattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.example.psa.entity.CoeRequestLog;
import com.example.psa.entity.Employee;
import com.example.psa.entity.User;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.CoeRequestLogRepository;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The COE request log. Previewing a COE is only recorded in the audit log; when someone actually
 * asked for one (walk-in or email), staff log it here with the numbers printed on it.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
public class CoeRequestLogService {
    static final String AUDIT_TYPE = "COE_REQUEST";

    private final CoeRequestLogRepository repository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final RedisCache redisCache;

    @Transactional
    public CoeRequestLogResponse log(UUID actorUserId, String employeeNumber, LogCoeRequest request) {
        Employee e = employee(employeeNumber);
        String coeNumber = request.coeNumber().trim();
        if (repository.existsByCoeNumberIgnoreCase(coeNumber)) {
            throw new DuplicateResourceException("COE no. " + coeNumber + " is already logged.");
        }

        CoeRequestLog r = new CoeRequestLog();
        r.setEmployee(e);
        r.setChannel(request.channel());
        String purpose = request.purpose() == null ? null : request.purpose().trim();
        r.setPurpose(purpose == null || purpose.isEmpty() ? null : purpose);
        r.setRequestedOn(request.requestedOn());
        r.setReferenceNumber(request.referenceNumber().trim());
        r.setCoeNumber(coeNumber);
        r.setLoggedBy(userRepository.getReferenceById(actorUserId));
        repository.save(r);

        auditService.log(actorUserId, new AuditEntry(AuditAction.CREATE, AUDIT_TYPE, e.getId(), details(r)));
        redisCache.evictAllAfterCommit("dashboard");
        return toResponse(r, displayName(userRepository.findById(actorUserId).orElse(null)));
    }

    @Transactional(readOnly = true)
    public List<CoeRequestLogResponse> list(String employeeNumber) {
        Employee e = employee(employeeNumber);
        return repository.findByEmployeeIdOrderByRequestedOnDescCreatedAtDesc(e.getId()).stream()
                .map(r -> toResponse(r, displayName(r.getLoggedBy())))
                .toList();
    }

    /** The log across all employees, newest first, searchable by person, numbers or purpose. */
    @Transactional(readOnly = true)
    public PageResponse<CoeRequestLogListItem> listAll(String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100));
        return PageResponse.from(repository.search(LikePattern.contains(q), pageable).map(r -> {
            Employee e = r.getEmployee();
            String name = e.getPeople() == null ? null
                    : (Objects.toString(e.getPeople().getFirstName(), "") + " "
                    + Objects.toString(e.getPeople().getLastName(), "")).trim();
            return new CoeRequestLogListItem(r.getId(), e.getId(), e.getEmployeeNumber(), name,
                    r.getChannel(), r.getPurpose(), r.getRequestedOn(), r.getReferenceNumber(),
                    r.getCoeNumber(), displayName(r.getLoggedBy()), r.getCreatedAt());
        }));
    }

    /** Removes an entry logged by mistake. */
    @Transactional
    public void delete(UUID actorUserId, UUID id) {
        CoeRequestLog r = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("COE request not found."));
        UUID employeeId = r.getEmployee().getId();
        Map<String, Object> details = details(r);
        repository.delete(r);
        auditService.log(actorUserId, new AuditEntry(AuditAction.DELETE, AUDIT_TYPE, employeeId, details));
        redisCache.evictAllAfterCommit("dashboard");
    }

    private Employee employee(String employeeNumber) {
        return employeeRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeNumber));
    }

    // audit values must be plain strings
    private static Map<String, Object> details(CoeRequestLog r) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("coeNumber", r.getCoeNumber());
        d.put("referenceNumber", r.getReferenceNumber());
        d.put("channel", r.getChannel().name());
        d.put("requestedOn", String.valueOf(r.getRequestedOn()));
        if (r.getPurpose() != null) d.put("purpose", r.getPurpose());
        return d;
    }

    private static CoeRequestLogResponse toResponse(CoeRequestLog r, String loggedBy) {
        return new CoeRequestLogResponse(r.getId(), r.getChannel(), r.getPurpose(), r.getRequestedOn(),
                r.getReferenceNumber(), r.getCoeNumber(), loggedBy, r.getCreatedAt());
    }

    private static String displayName(User u) {
        if (u == null) return null;
        if (u.getPeople() != null && u.getPeople().getFirstName() != null) {
            return (u.getPeople().getFirstName() + " " + Objects.toString(u.getPeople().getLastName(), "")).trim();
        }
        return u.getUsername();
    }
}
