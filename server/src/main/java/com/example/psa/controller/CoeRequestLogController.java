package com.example.psa.controller;

import com.example.psa.dto.request.coe.LogCoeRequest;
import com.example.psa.dto.response.coe.CoeRequestLogListItem;
import com.example.psa.dto.response.coe.CoeRequestLogResponse;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.CoeRequestLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** COEs someone actually asked for (walk-in or email). Previews are not logged here. */
@RestController
@RequestMapping("/api/hr/coe-requests")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
public class CoeRequestLogController {
    private final CoeRequestLogService service;

    /** The log across all employees (Employee page › COE Request Log), newest first. */
    @GetMapping
    public PageResponse<CoeRequestLogListItem> listAll(@RequestParam(defaultValue = "") String q,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "25") int size) {
        return service.listAll(q, page, size);
    }

    @GetMapping("/{employeeNumber}")
    public List<CoeRequestLogResponse> list(@PathVariable String employeeNumber) {
        return service.list(employeeNumber);
    }

    @PostMapping("/{employeeNumber}")
    @ResponseStatus(HttpStatus.CREATED)
    public CoeRequestLogResponse log(@PathVariable String employeeNumber,
                                     @Valid @RequestBody LogCoeRequest request,
                                     @AuthenticationPrincipal TokenClaims claims) {
        return service.log(claims.userId(), employeeNumber, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        service.delete(claims.userId(), id);
    }
}
