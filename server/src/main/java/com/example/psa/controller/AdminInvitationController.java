package com.example.psa.controller;

import com.example.psa.dto.request.CreateInvitationRequest;
import com.example.psa.dto.response.invitation.CreatedInvitationResponse;
import com.example.psa.dto.response.invitation.InvitationResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.InvitationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/invitations")
@RequiredArgsConstructor
public class AdminInvitationController {
    private final InvitationService invitationService;

    @GetMapping
    public List<InvitationResponse> list() {
        return invitationService.listOpen();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedInvitationResponse create(@Valid @RequestBody CreateInvitationRequest request,
                                            @AuthenticationPrincipal TokenClaims claims) {
        return invitationService.create(claims.userId(), request.email(), request.role());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        invitationService.revoke(claims.userId(), id);
    }
}
