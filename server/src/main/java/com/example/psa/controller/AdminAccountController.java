package com.example.psa.controller;

import com.example.psa.dto.request.UpdateAccountRoleRequest;
import com.example.psa.dto.request.UpdateAccountStatusRequest;
import com.example.psa.dto.response.account.AccountResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

    @PatchMapping("/{id}/status")
    public AccountResponse changeStatus(@PathVariable UUID id,
                                        @Valid @RequestBody UpdateAccountStatusRequest request,
                                        @AuthenticationPrincipal TokenClaims claims) {
        return accountService.changeStatus(claims.userId(), id, request.status());
    }
}
