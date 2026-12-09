package com.example.psa.service;

import com.example.psa.util.LikePattern;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.employee.EmployeeDetailResponse;
import com.example.psa.dto.response.employee.EmployeeListResponse;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.dto.response.search.EmployeeSearchResponse;
import com.example.psa.entity.Employee;
import com.example.psa.repository.EmployeeRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final com.example.psa.repository.EmploymentContractRepository contractRepository;
    private final RedisCache redisCache;

    //  FETCH EMPLOYEE DETAILS
    @Transactional(readOnly = true)
    public EmployeeDetailResponse getEmployeeDetails(UUID id) {
        return redisCache.getOrLoad(
                "employee",
                id.toString(),
                new TypeReference<EmployeeDetailResponse>() {},
                RedisCache.DETAIL_TTL,
                () -> loadEmployeeDetails(id)
        );
    }

    // the signed-in staff member's own record, for the My Profile page
    public EmployeeDetailResponse getMyEmployeeDetails(UUID userId) {
        UUID id = employeeRepository.findEmployeeIdByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Your account isn't linked to an employee record."));
        return getEmployeeDetails(id);
    }

    private EmployeeDetailResponse loadEmployeeDetails(UUID id) {
        Employee e = employeeRepository.findDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));
        return EmployeeDetailResponse.from(e, ServiceLengthCalculator.of(
                contractRepository.findPeriods(id).stream()
                        .map(p -> new ServiceLengthCalculator.Period(p.startDate(), p.endDate()))
                        .toList(),
                java.time.LocalDate.now()));
    }

    //  FETCH EMPLOYEES LISTS
    @Transactional(readOnly = true)
    public PageResponse<EmployeeListResponse> getEmployeesList(String q, EmploymentStatus status, Pageable pageable) {
        String term = (q == null) ? "" : q.trim();

        if (!term.isEmpty()) {   // searches aren't cached: too many distinct keys
            return fetchEmployeesListFromDb(LikePattern.contains(term), status, pageable);
        }

        String key = pageable.getPageNumber() + ":" + pageable.getPageSize() + ":" + pageable.getSort()
                + ":" + (status == null ? "ALL" : status.name());
        return redisCache.getOrLoad(
                "employeeList",
                key,
                new TypeReference<PageResponse<EmployeeListResponse>>() {},
                Duration.ofHours(1),
                () -> fetchEmployeesListFromDb("", status, pageable)
        );
    }

    //  SEARCH QUERY
    @Transactional(readOnly = true)
    public List<EmployeeSearchResponse> searchEmployees(String q, int limit) {
        String term = LikePattern.term(q);
        if (term.length() < 2) {
            return List.of();
        }
        int size = Math.clamp(limit, 1, 20);
        return employeeRepository.search(term, LikePattern.contains(term), LikePattern.startsWith(term),
                PageRequest.of(0, size));
    }

    //  HELPER & FALLBACK METHOD (DB CALL) FOR getEmployeesList
    private PageResponse<EmployeeListResponse> fetchEmployeesListFromDb(String pattern, EmploymentStatus status,
                                                                     Pageable pageable) {
        return PageResponse.from(
                employeeRepository.findEmployeeList(pattern, status, pageable)
        );
    }
}