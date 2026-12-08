package com.example.psa.controller;

import com.example.psa.dto.request.BranchActiveRequest;
import com.example.psa.dto.request.BranchRequest;
import com.example.psa.dto.response.branch.BranchRow;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.BranchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Settings > Masterlist > Branches. /api/admin/** is Admin only (SecurityConfig). */
@RestController
@RequestMapping("/api/admin/branches")
@RequiredArgsConstructor
public class AdminBranchController {
    private final BranchService branchService;

    @GetMapping
    public List<BranchRow> masterlist() {
        return branchService.masterlist();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BranchRow create(@Valid @RequestBody BranchRequest request,
                            @AuthenticationPrincipal TokenClaims claims) {
        return branchService.create(claims.userId(), request);
    }

    @PutMapping("/{id}")
    public BranchRow update(@PathVariable UUID id,
                            @Valid @RequestBody BranchRequest request,
                            @AuthenticationPrincipal TokenClaims claims) {
        return branchService.update(claims.userId(), id, request);
    }

    @PutMapping("/{id}/active")
    public BranchRow setActive(@PathVariable UUID id,
                               @Valid @RequestBody BranchActiveRequest request,
                               @AuthenticationPrincipal TokenClaims claims) {
        return branchService.setActive(claims.userId(), id, request.active());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        branchService.delete(claims.userId(), id);
    }
}
