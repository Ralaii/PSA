package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.employee.EmployeeNumberHistoryResponse;
import com.example.psa.entity.Employee;
import com.example.psa.entity.EmployeeNumberHistory;
import com.example.psa.entity.User;
import com.example.psa.exception.BadRequestException;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.EmployeeNumberHistoryRepository;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Employee numbers in the unit's format, SR-&lt;year hired&gt;-&lt;number&gt; (e.g. SR-2025-0001), the
 * number counting up within each year. The suggestion is only a default: staff may type another.
 * A number can be changed later; the old one is kept with the year hired, the date and who changed it.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
public class EmployeeNumberService {
    static final String PREFIX = "SR";
    static final int DIGITS = 4;

    private final EmployeeRepository employeeRepository;
    private final EmployeeNumberHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final RedisCache redisCache;

    /** The next free SR number for the year of the hire date (this year if none). */
    @Transactional(readOnly = true)
    public String suggest(LocalDate hireDate) {
        int year = (hireDate != null ? hireDate : LocalDate.now()).getYear();
        String prefix = prefix(year);
        int next = nextSequence(employeeRepository.findNumbersLike(prefix + "%"), year);
        String number = format(year, next);
        while (employeeRepository.existsByEmployeeNumber(number)) {   // e.g. a number typed by hand
            number = format(year, ++next);
        }
        return number;
    }

    @Transactional
    public String change(UUID actorUserId, UUID employeeId, String requested) {
        Employee e = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        String number = requested == null ? "" : requested.trim();
        if (number.isEmpty()) throw new BadRequestException("Enter the new employee number.");
        String old = e.getEmployeeNumber();
        if (number.equals(old)) throw new BadRequestException("That is already this employee's number.");
        if (employeeRepository.existsByEmployeeNumber(number)) {
            throw new DuplicateResourceException("Employee number " + number + " is already in use.");
        }

        EmployeeNumberHistory h = new EmployeeNumberHistory();
        h.setEmployee(e);
        h.setOldNumber(old);
        h.setNewNumber(number);
        h.setYearHired(e.getHireDate() == null ? null : e.getHireDate().getYear());
        h.setChangedBy(userRepository.getReferenceById(actorUserId));
        historyRepository.save(h);

        e.setEmployeeNumber(number);

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("oldNumber", old);
        changes.put("newNumber", number);
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "EMPLOYEE_NUMBER", e.getId(), changes));
        redisCache.evictAllAfterCommit("employee", "employeeList", "branchMasterlist", "positionMasterlist");
        return number;
    }

    @Transactional(readOnly = true)
    public List<EmployeeNumberHistoryResponse> history(UUID employeeId) {
        if (!employeeRepository.existsById(employeeId)) throw new ResourceNotFoundException("Employee not found.");
        return historyRepository.findByEmployeeIdOrderByChangedAtDesc(employeeId).stream()
                .map(h -> new EmployeeNumberHistoryResponse(h.getOldNumber(), h.getNewNumber(), h.getYearHired(),
                        h.getChangedAt(), displayName(h.getChangedBy())))
                .toList();
    }

    // ---- format ----

    static String prefix(int year) {
        return PREFIX + "-" + year + "-";
    }

    static String format(int year, int sequence) {
        return prefix(year) + String.format("%0" + DIGITS + "d", sequence);
    }

    /** One more than the highest SR-&lt;year&gt;-&lt;digits&gt; among the numbers; others are ignored. */
    static int nextSequence(Collection<String> numbers, int year) {
        Pattern p = Pattern.compile("^" + Pattern.quote(prefix(year)) + "(\\d+)$");
        int max = 0;
        for (String n : numbers) {
            if (n == null) continue;
            Matcher m = p.matcher(n.trim());
            if (m.matches() && m.group(1).length() <= 9) max = Math.max(max, Integer.parseInt(m.group(1)));
        }
        return max + 1;
    }

    private static String displayName(User u) {
        if (u == null) return null;
        if (u.getPeople() != null && u.getPeople().getFirstName() != null) {
            return (u.getPeople().getFirstName() + " " + Objects.toString(u.getPeople().getLastName(), "")).trim();
        }
        return u.getUsername();
    }
}
