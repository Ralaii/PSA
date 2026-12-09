package com.example.psa.controller;

import com.example.psa.dto.request.UpdateAccountRoleRequest;
import com.example.psa.dto.request.UpdateAccountStatusRequest;
import com.example.psa.dto.response.account.AccountResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/accounts")
@RequiredArgsConstructor
public class AdminAccountController {
    private final AccountService accountService;

    @GetMapping
    public List<AccountResponse> list(@AuthenticationPrincipal TokenClaims claims) {
        return accountService.list(claims.userId());
    }

    @PatchMapping("/{id}/role")
    public AccountResponse changeRole(@PathVariable UUID id,
                                      @Valid @RequestBody UpdateAccountRoleRequest request,
                                      @AuthenticationPrincipal TokenClaims claims) {
        return accountService.changeRole(claims.userId(), id, request.role());
    }

    /** Super Admin only: hands the Super Admin role to this (active Admin) account. */
    @PostMapping("/{id}/transfer-superadmin")
    public AccountResponse transferSuperAdmin(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        return accountService.transferSuperAdmin(claims.userId(), id);
    }

    /** Rejects a sign-up awaiting approval (deletes it). */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        accountService.rejectPending(claims.userId(), id);
    }

    @PatchMapping("/{id}/status")
    public AccountResponse changeStatus(@PathVariable UUID id,
                                        @Valid @RequestBody UpdateAccountStatusRequest request,
                                        @AuthenticationPrincipal TokenClaims claims) {
        return accountService.changeStatus(claims.userId(), id, request.status());
    }
}
