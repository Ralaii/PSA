package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.coe.LogCoeRequest;
import com.example.psa.dto.response.coe.CoeRequestLogListItem;
import com.example.psa.dto.response.coe.CoeRequestLogResponse;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.util.LikePattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.example.psa.entity.CoeRequestLog;
import com.example.psa.entity.CoeRequestPdf;
import com.example.psa.entity.Employee;
import com.example.psa.entity.User;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.CoeRequestLogRepository;
import com.example.psa.repository.CoeRequestPdfRepository;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The COE request log. Previewing a COE is only recorded in the audit log; when someone actually
 * asked for one (walk-in or email), staff log it here with the numbers printed on it, and the PDF
 * is saved as it was at that moment. Deleting hides an entry (soft delete); it can be restored.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
public class CoeRequestLogService {
    static final String AUDIT_TYPE = "COE_REQUEST";

    /** A saved COE file, ready to send. */
    public record CoeFile(String fileName, byte[] data) {}

    private final CoeRequestLogRepository repository;
    private final CoeRequestPdfRepository pdfRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final HrService hrService;
    private final AuditService auditService;
    private final RedisCache redisCache;

    /** Logs the request and saves the COE PDF built from the same inputs as the preview. */
    @Transactional
    public CoeRequestLogResponse log(UUID actorUserId, String employeeNumber, LogCoeRequest request) {
        Employee e = employee(employeeNumber);
        String coeNumber = request.coeNumber().trim();
        String referenceNumber = request.referenceNumber().trim();
        requireUnusedNumbers(coeNumber, referenceNumber, " is already logged.");

        CoeRequestLog r = new CoeRequestLog();
        r.setEmployee(e);
        r.setChannel(request.channel());
        String purpose = request.purpose() == null ? null : request.purpose().trim();
        r.setPurpose(purpose == null || purpose.isEmpty() ? null : purpose);
        r.setRequestedOn(request.requestedOn());
        r.setReferenceNumber(referenceNumber);
        r.setCoeNumber(coeNumber);
        r.setLoggedBy(userRepository.getReferenceById(actorUserId));
        repository.saveAndFlush(r);

        // same transaction: if the PDF can't be built, nothing is logged
        byte[] pdf = hrService.renderCoe(e, request.toCoeRequest()).pdf();
        pdfRepository.save(new CoeRequestPdf(r.getId(), pdf));

        Map<String, Object> details = details(r);
        details.put("pdfSaved", "true");
        auditService.log(actorUserId, new AuditEntry(AuditAction.CREATE, AUDIT_TYPE, e.getId(), details));
        redisCache.evictAllAfterCommit("dashboard");
        return toResponse(r, displayName(userRepository.findById(actorUserId).orElse(null)), true);
    }

    @Transactional(readOnly = true)
    public List<CoeRequestLogResponse> list(String employeeNumber) {
        Employee e = employee(employeeNumber);
        List<CoeRequestLog> rows = repository.findByEmployeeIdAndDeletedAtIsNullOrderByRequestedOnDescCreatedAtDesc(e.getId());
        Set<UUID> withPdf = rows.isEmpty() ? Set.of() : pdfRepository.findIdsIn(rows.stream().map(CoeRequestLog::getId).toList());
        return rows.stream()
                .map(r -> toResponse(r, displayName(r.getLoggedBy()), withPdf.contains(r.getId())))
                .toList();
    }

    /**
     * The log across all employees, newest first, searchable by person, numbers or purpose.
     * deleted: list only deleted entries instead. withPdf: only entries with a saved PDF (Files › COE).
     */
    @Transactional(readOnly = true)
    public PageResponse<CoeRequestLogListItem> listAll(String q, boolean deleted, boolean withPdf, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100));
        Page<CoeRequestLog> rows = repository.search(LikePattern.contains(q), deleted, withPdf, pageable);
        Set<UUID> hasPdf = rows.isEmpty() ? Set.of()
                : pdfRepository.findIdsIn(rows.getContent().stream().map(CoeRequestLog::getId).toList());
        return PageResponse.from(rows.map(r -> {
            Employee e = r.getEmployee();
            String name = e.getPeople() == null ? null
                    : (Objects.toString(e.getPeople().getFirstName(), "") + " "
                    + Objects.toString(e.getPeople().getLastName(), "")).trim();
            return new CoeRequestLogListItem(r.getId(), e.getId(), e.getEmployeeNumber(), name,
                    r.getChannel(), r.getPurpose(), r.getRequestedOn(), r.getReferenceNumber(),
                    r.getCoeNumber(), displayName(r.getLoggedBy()), r.getCreatedAt(),
                    hasPdf.contains(r.getId()), r.getDeletedAt(), displayName(r.getDeletedBy()));
        }));
    }

    /** The COE PDF saved when the request was logged (also for deleted entries). */
    @Transactional(readOnly = true)
    public CoeFile pdf(UUID id) {
        CoeRequestLog r = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("COE request not found."));
        CoeRequestPdf pdf = pdfRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No COE file was saved for this request."));
        return new CoeFile("COE-" + r.getCoeNumber().replaceAll("[^A-Za-z0-9._-]", "_") + ".pdf", pdf.getData());
    }

    /** Hides an entry logged by mistake. It stays, with its PDF, and can be restored. */
    @Transactional
    public void delete(UUID actorUserId, UUID id) {
        CoeRequestLog r = repository.findById(id)
                .filter(x -> x.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("COE request not found."));
        r.setDeletedAt(Instant.now());
        r.setDeletedBy(userRepository.getReferenceById(actorUserId));
        auditService.log(actorUserId, new AuditEntry(AuditAction.DELETE, AUDIT_TYPE, r.getEmployee().getId(), details(r)));
        redisCache.evictAllAfterCommit("dashboard");
    }

    /** Brings a deleted entry back, unless its COE no. or reference no. has since been logged again. */
    @Transactional
    public void restore(UUID actorUserId, UUID id) {
        CoeRequestLog r = repository.findById(id)
                .filter(x -> x.getDeletedAt() != null)
                .orElseThrow(() -> new ResourceNotFoundException("That COE request isn't deleted."));
        requireUnusedNumbers(r.getCoeNumber(), r.getReferenceNumber(),
                " was logged again after this was deleted. Delete that entry first.");
        r.setDeletedAt(null);
        r.setDeletedBy(null);
        auditService.log(actorUserId, new AuditEntry(AuditAction.RESTORE, AUDIT_TYPE, r.getEmployee().getId(), details(r)));
        redisCache.evictAllAfterCommit("dashboard");
    }

    /** The COE no. and the reference no. are each unique among entries in use (case ignored). */
    private void requireUnusedNumbers(String coeNumber, String referenceNumber, String problem) {
        if (repository.existsByCoeNumberIgnoreCaseAndDeletedAtIsNull(coeNumber)) {
            throw new DuplicateResourceException("COE no. " + coeNumber + problem);
        }
        if (repository.existsByReferenceNumberIgnoreCaseAndDeletedAtIsNull(referenceNumber)) {
            throw new DuplicateResourceException("Reference no. " + referenceNumber + problem);
        }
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

    private static CoeRequestLogResponse toResponse(CoeRequestLog r, String loggedBy, boolean hasPdf) {
        return new CoeRequestLogResponse(r.getId(), r.getChannel(), r.getPurpose(), r.getRequestedOn(),
                r.getReferenceNumber(), r.getCoeNumber(), loggedBy, r.getCreatedAt(), hasPdf);
    }

    private static String displayName(User u) {
        if (u == null) return null;
        if (u.getPeople() != null && u.getPeople().getFirstName() != null) {
            return (u.getPeople().getFirstName() + " " + Objects.toString(u.getPeople().getLastName(), "")).trim();
        }
        return u.getUsername();
    }
}
