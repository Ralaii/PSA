package com.example.psa.controller;

import com.example.psa.dto.request.AcceptInvitationRequest;
import com.example.psa.dto.response.auth.RegisterResponse;
import com.example.psa.dto.response.invitation.InvitationPreview;
import com.example.psa.service.InvitationService;
import com.example.psa.security.RlsContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** The invite link's page: public, the token in the URL is the proof. */
@RestController
@RequestMapping("/api/auth/invitations")
@RequiredArgsConstructor
public class InvitationController {
    private final InvitationService invitationService;

    @GetMapping("/{token}")
    public InvitationPreview preview(@PathVariable String token) {
        return RlsContext.asSystem(() -> invitationService.preview(token));
    }

    @PostMapping("/{token}/accept")
    public RegisterResponse accept(@PathVariable String token,
                                   @Valid @RequestBody AcceptInvitationRequest request) {
        return RlsContext.asSystem(() -> invitationService.accept(token, request));
    }
}
