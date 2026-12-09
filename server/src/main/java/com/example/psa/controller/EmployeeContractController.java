package com.example.psa.controller;

import com.example.psa.dto.request.contract.ContractEvaluationRequest;
import com.example.psa.dto.request.contract.ContractExtensionRequest;
import com.example.psa.dto.request.contract.ContractRequest;
import com.example.psa.dto.request.contract.LinkContractFileRequest;
import com.example.psa.dto.response.contract.ContractResponse;
import com.example.psa.dto.response.contract.EmployeeContractResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.ContractService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/employees/{employeeId}/contracts")
@RequiredArgsConstructor
public class EmployeeContractController {
    private final ContractService contractService;
    private final com.example.psa.service.ContractEvaluationHistoryService evaluationHistory;

    @GetMapping
    public EmployeeContractResponse get(@PathVariable UUID employeeId) {
        return contractService.get(employeeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContractResponse create(@PathVariable UUID employeeId, @Valid @RequestBody ContractRequest req,
                                   @AuthenticationPrincipal TokenClaims claims) {
        return contractService.create(claims.userId(), employeeId, req);
    }

    @PutMapping("/{contractId}")
    public ContractResponse update(@PathVariable UUID employeeId, @PathVariable UUID contractId,
                                   @Valid @RequestBody ContractRequest req,
                                   @AuthenticationPrincipal TokenClaims claims) {
        return contractService.update(claims.userId(), employeeId, contractId, req);
    }

    @PostMapping("/{contractId}/extensions")
    @ResponseStatus(HttpStatus.CREATED)
    public ContractResponse addExtension(@PathVariable UUID employeeId, @PathVariable UUID contractId,
                                         @Valid @RequestBody ContractExtensionRequest req,
                                         @AuthenticationPrincipal TokenClaims claims) {
        return contractService.addExtension(claims.userId(), employeeId, contractId, req);
    }

    @PutMapping("/extensions/{extensionId}")
    public ContractResponse updateExtension(@PathVariable UUID employeeId, @PathVariable UUID extensionId,
                                            @Valid @RequestBody ContractExtensionRequest req,
                                            @AuthenticationPrincipal TokenClaims claims) {
        return contractService.updateExtension(claims.userId(), employeeId, extensionId, req);
    }

    /** Supervisor remarks and the Unsatisfactory tag (HR and Admins; audited). */
    @PutMapping("/{contractId}/evaluation")
    public ContractResponse evaluate(@PathVariable UUID employeeId, @PathVariable UUID contractId,
                                     @Valid @RequestBody ContractEvaluationRequest req,
                                     @AuthenticationPrincipal TokenClaims claims) {
        return contractService.evaluate(claims.userId(), employeeId, contractId, req);
    }

    /** Every saved state of the remarks and Unsatisfactory tag, newest first (HR and Admins). */
    @GetMapping("/{contractId}/evaluation/history")
    public java.util.List<com.example.psa.dto.response.contract.ContractEvaluationHistoryResponse> evaluationHistory(
            @PathVariable UUID employeeId, @PathVariable UUID contractId) {
        return evaluationHistory.history(employeeId, contractId);
    }

    /** Upload (or replace) the scanned contract; works for contracts and extensions. */
    @PostMapping("/{contractId}/file")
    public ContractResponse uploadFile(@PathVariable UUID employeeId, @PathVariable UUID contractId,
                                       @RequestPart("file") MultipartFile file,
                                       @AuthenticationPrincipal TokenClaims claims) {
        return contractService.uploadFile(claims.userId(), employeeId, contractId, file);
    }

    /** Attach a contract PDF already on the person's record. */
    @PutMapping("/{contractId}/file")
    public ContractResponse linkFile(@PathVariable UUID employeeId, @PathVariable UUID contractId,
                                     @Valid @RequestBody LinkContractFileRequest req,
                                     @AuthenticationPrincipal TokenClaims claims) {
        return contractService.linkFile(claims.userId(), employeeId, contractId, req.documentId());
    }
}
