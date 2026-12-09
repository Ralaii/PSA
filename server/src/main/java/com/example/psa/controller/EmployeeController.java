package com.example.psa.controller;

import com.example.psa.dto.request.CreateEmployeeRequest;
import com.example.psa.dto.request.UpdateEmployeeRequest;
import com.example.psa.dto.response.employee.EmployeeDetailResponse;
import com.example.psa.dto.response.employee.EmployeeEditResponse;
import com.example.psa.dto.response.employee.EmployeeListResponse;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.search.EmployeeSearchResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.EmployeeCreateService;
import com.example.psa.service.EmployeeService;
import com.example.psa.service.EmployeeUpdateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {
    private final EmployeeService employeeService;
    private final EmployeeUpdateService employeeUpdateService;
    private final EmployeeCreateService employeeCreateService;

    @GetMapping
    public PageResponse<EmployeeListResponse> getEmployeesList(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) EmploymentStatus status,
            @PageableDefault(size = 25, sort = "employeeNumber")Pageable pageable){
        return employeeService.getEmployeesList(q, status, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeEditResponse createEmployee(@Valid @RequestBody CreateEmployeeRequest createEmployeeRequest,
                                               @AuthenticationPrincipal TokenClaims claims){
        return employeeCreateService.createEmployee(claims.userId(), createEmployeeRequest);
    }

    // the signed-in user's own employee record (My Profile)
    @GetMapping("/me")
    public EmployeeDetailResponse getMyEmployee(@AuthenticationPrincipal TokenClaims claims){
        return employeeService.getMyEmployeeDetails(claims.userId());
    }

    @GetMapping("/{id}")
    public EmployeeDetailResponse getEmployee(@PathVariable UUID id){
        return employeeService.getEmployeeDetails(id);
    }

    // values for the Edit Employee form
    @GetMapping("/{id}/edit")
    public EmployeeEditResponse getEmployeeForEdit(@PathVariable UUID id){
        return employeeUpdateService.getEmployeeForEdit(id);
    }

    @PatchMapping("/{id}")
    public EmployeeEditResponse updateEmployee(@PathVariable UUID id,
                                               @Valid @RequestBody UpdateEmployeeRequest updateEmployeeRequest,
                                               @AuthenticationPrincipal TokenClaims claims){
        return employeeUpdateService.updateEmployee(claims.userId(), id, updateEmployeeRequest);
    }

    @GetMapping("/search")
    public List<EmployeeSearchResponse> searchEmployees(@RequestParam String q,
                                                        @RequestParam(defaultValue = "5") int limit) {
        return  employeeService.searchEmployees(q, limit);
    }
}