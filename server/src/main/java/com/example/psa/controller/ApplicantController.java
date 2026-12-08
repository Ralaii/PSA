package com.example.psa.controller;

import com.example.psa.dto.applicant.ApplicationFormResponse;
import com.example.psa.dto.applicantShared.JobPostingOption;
import com.example.psa.dto.request.applicantHelper.*;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.ApplicationFormService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applicant")
@RequiredArgsConstructor
@PreAuthorize("hasRole('APPLICANT')")
public class ApplicantController {
    private final ApplicationFormService applicationFormService;

    @GetMapping("/application")
    public ApplicationFormResponse getApplication(@AuthenticationPrincipal TokenClaims claims) {
        return applicationFormService.getForm(claims.userId());
    }

    @GetMapping("/job-postings")
    public List<JobPostingOption> openPostings() {
        return applicationFormService.findOpenPostings();
    }

    @PutMapping("/application/personal")
    public ResponseEntity<Void> savePersonal(@Valid @RequestBody SavePersonalRequest request,
                                             @AuthenticationPrincipal TokenClaims claims) {
        applicationFormService.savePersonal(claims.userId(), request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/application/info")
    public ResponseEntity<Void> saveInfo(@Valid @RequestBody SaveInfoRequest request,
                                         @AuthenticationPrincipal TokenClaims claims) {
        applicationFormService.saveInfo(claims.userId(), request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/application/contact")
    public ResponseEntity<Void> saveContact(@Valid @RequestBody SaveContactRequest request,
                                            @AuthenticationPrincipal TokenClaims claims) {
        applicationFormService.saveContact(claims.userId(), request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/application/cover-letter")
    public ResponseEntity<Void> saveCoverLetter(@Valid @RequestBody SaveCoverLetterRequest request,
                                                @AuthenticationPrincipal TokenClaims claims) {
        applicationFormService.saveCoverLetter(claims.userId(), request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/application/work-history")
    public ResponseEntity<Void> saveWorkHistory(@Valid @RequestBody SaveWorkHistoryRequest request,
                                                @AuthenticationPrincipal TokenClaims claims) {
        applicationFormService.saveWorkHistory(claims.userId(), request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/application/education")
    public ResponseEntity<Void> saveEducation(@Valid @RequestBody SaveEducationRequest request,
                                              @AuthenticationPrincipal TokenClaims claims) {
        applicationFormService.saveEducation(claims.userId(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/application/submit")
    public ResponseEntity<Void> submit(@AuthenticationPrincipal TokenClaims claims) {
        applicationFormService.submit(claims.userId());
        return ResponseEntity.noContent().build();
    }
}