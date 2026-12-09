package com.example.psa.controller;

import com.example.psa.dto.request.ChangePasswordRequest;
import com.example.psa.dto.request.ChangeUsernameRequest;
import com.example.psa.dto.response.auth.ResponseMe;
import com.example.psa.entity.User;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.security.AuthCookieFactory;
import com.example.psa.security.JwtFilter;
import com.example.psa.security.JwtUtil;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.MyAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** The signed-in person's own sign-in details. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class MyAccountController {
    private final MyAccountService myAccountService;
    private final JwtUtil jwtUtil;
    private final AuthCookieFactory cookieFactory;
    private final EmployeeRepository employeeRepository;

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal TokenClaims claims,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        myAccountService.changePassword(claims.userId(), claims.sessionId(),
                request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    /** The token carries the username, so a fresh one is issued for this session straight away. */
    @PutMapping("/username")
    public ResponseEntity<ResponseMe> changeUsername(@AuthenticationPrincipal TokenClaims claims,
                                                     @Valid @RequestBody ChangeUsernameRequest request,
                                                     HttpServletRequest httpRequest) {
        User user = myAccountService.changeUsername(claims.userId(), request.username(), request.currentPassword());
        String jwt = jwtUtil.generateToken(user.getId(), claims.sessionId(), user.getUsername(), user.getRole());
        String name = employeeRepository.findEmployeeNameByUserId(user.getId()).orElse(user.getUsername());

        ResponseEntity.BodyBuilder ok = ResponseEntity.ok();
        if (JwtFilter.hasBearer(httpRequest)) {
            ok.header(JwtFilter.RENEWED_TOKEN_HEADER, jwt);
        } else {
            ok.header(HttpHeaders.SET_COOKIE, cookieFactory.create(jwt).toString());
        }
        return ok.body(ResponseMe.from(user, name));
    }
}
