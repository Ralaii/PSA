package com.example.psa.service;

import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.employee.EmployeeDetailResponse;
import com.example.psa.dto.response.employee.EmployeeListResponse;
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
    private final RedisCache redisCache;

    //  FETCH EMPLOYEE DETAILS
    @Transactional(readOnly = true)
    public EmployeeDetailResponse getEmployeeDetails(UUID id) {
        return redisCache.getOrLoad(
                "employee",
                id.toString(),
                new TypeReference<EmployeeDetailResponse>() {},
                Duration.ofHours(1),
                () -> loadEmployeeDetails(id)
        );
    }

    private EmployeeDetailResponse loadEmployeeDetails(UUID id) {
        Employee e = employeeRepository.findDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));
        return EmployeeDetailResponse.from(e);
    }

    //  FETCH EMPLOYEES LISTS
    @Transactional(readOnly = true)
    public PageResponse<EmployeeListResponse> getEmployeesList(String q, Pageable pageable) {
        String term = (q == null) ? "" : q.trim();

        if (!term.isEmpty()) {
            return searchEmployeesFromDb(term, pageable);
        }

        String key = pageable.getPageNumber() + ":" + pageable.getPageSize() + ":" + pageable.getSort();
        return redisCache.getOrLoad(
                "employeeList",
                key,
                new TypeReference<PageResponse<EmployeeListResponse>>() {},
                Duration.ofHours(1),
                () -> fetchEmployeesListFromDb(pageable)
        );
    }

    private PageResponse<EmployeeListResponse> searchEmployeesFromDb(String term, Pageable pageable) {
        return PageResponse.from(
                employeeRepository.searchPage(term, pageable)
                        .map(EmployeeListResponse::from)
        );
    }

    //  SEARCH QUERY
    @Transactional(readOnly = true)
    public List<EmployeeSearchResponse> searchEmployees(String q, int limit) {
        String term = q == null ? "" : q.trim().toLowerCase();
        if (term.length() < 2) {
            return List.of();
        }
        int size = Math.clamp(limit, 1, 20);
        return employeeRepository.search(term, PageRequest.of(0, size));
    }

    //  HELPER & FALLBACK METHOD (DB CALL) FOR getEmployeesList
    private PageResponse<EmployeeListResponse> fetchEmployeesListFromDb(Pageable pageable) {
        return PageResponse.from(
                employeeRepository.findAllEmployeeList(pageable)
        );
    }
}