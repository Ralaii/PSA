package com.example.psa.controller;

import com.example.psa.dto.pdf.CoeRequest;
import com.example.psa.dto.request.CreateJobPostingRequest;
import com.example.psa.dto.response.common.CreatedResponse;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.jobposting.ApplicantResponse;
import com.example.psa.dto.response.jobposting.JobPostingDetailsResponse;
import com.example.psa.dto.response.jobposting.JobPostingListResponse;
import com.example.psa.enums.ApplicationStatus;
import com.example.psa.enums.JobPostingStatus;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.HrService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/hr/")
@RequiredArgsConstructor
@PreAuthorize(("hasAnyRole('ADMIN', 'HR')"))
public class HrController {
    private final HrService hrService;

    @PostMapping(value = "/preview-coe/{employeeNumber}/preview", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> previewHtml(@PathVariable String employeeNumber,
                                              @Valid @RequestBody CoeRequest request,
                                              @AuthenticationPrincipal TokenClaims claims) {
        byte[] pdf = hrService.generateCoePdf(claims.userId(), employeeNumber, request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"coe.pdf\"")
                .body(pdf);
    }

    @GetMapping("/job-postings")
    public JobPostingListResponse jobPostingList(
            @RequestParam(required = false) JobPostingStatus status,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal TokenClaims claims) {
        return hrService.JobList(status, mine, q, claims.userId(), pageable);
    }

    @GetMapping("/job-postings/{id}")
    public JobPostingDetailsResponse getJobPostingDetails(@PathVariable UUID id) {
        return hrService.getJobPostingDetails(id);
    }

    @GetMapping("/job-postings/{id}/applicants")
    public PageResponse<ApplicantResponse> getApplicants(
            @PathVariable UUID id,
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 25) Pageable pageable) {
        return hrService.getJobPostingApplicants(id, status, pageable);
    }

    @PostMapping("/postings")
    public ResponseEntity<CreatedResponse> createPosting(
            @Valid @RequestBody CreateJobPostingRequest request,
            @AuthenticationPrincipal TokenClaims claims
    ) {
        UUID id = hrService.createJobPost(request, claims.userId());
        return CreatedResponse.of(id);
    }
}
