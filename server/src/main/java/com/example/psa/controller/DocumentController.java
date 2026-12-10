package com.example.psa.controller;

import com.example.psa.dto.response.common.CreatedResponse;
import com.example.psa.dto.response.document.DocumentFile;
import com.example.psa.dto.response.document.DocumentResponse;
import com.example.psa.enums.DocumentType;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.ContractService;
import com.example.psa.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.document.FileRowResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/document")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class DocumentController {
    private final DocumentService documentService;
    private final ContractService contractService;

    @PostMapping(path = "/user/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CreatedResponse> upload(
            @RequestParam DocumentType type,
            @RequestParam(required = false) UUID applicationId,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal TokenClaims claims) {
        return CreatedResponse.of(documentService.uploadOwn(claims.userId(), type, applicationId, file));
    }

    @GetMapping("/user/documents")
    public List<DocumentResponse> listOwn(@AuthenticationPrincipal TokenClaims claims) {
        return documentService.listOwn(claims.userId());
    }

    @GetMapping("/user/documents/{id}")
    public ResponseEntity<byte[]> downloadOwn(@PathVariable UUID id,
                                              @AuthenticationPrincipal TokenClaims claims) {
        return pdf(documentService.downloadOwn(id, claims.userId()));
    }

    // ---- Files page (HR/ADMIN) ----

    @GetMapping("/documents")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public PageResponse<FileRowResponse> listFiles(@RequestParam(required = false) String q,
                                                   @RequestParam(required = false) DocumentType type,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "25") int size) {
        return documentService.listFiles(q, type, page, size);
    }

    /** Files › Contracts: contract PDFs by status (active, expiring, expired; empty = all). */
    @GetMapping("/documents/contracts")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public PageResponse<FileRowResponse> listContractFiles(@RequestParam(required = false) String q,
                                                           @RequestParam(required = false) String status,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "25") int size) {
        return contractService.listContractFiles(q, status, page, size);
    }

    @PostMapping(path = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<CreatedResponse> uploadForEmployee(
            @RequestParam UUID employeeId,
            @RequestParam DocumentType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiresAt,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal TokenClaims claims) {
        return CreatedResponse.of(documentService.uploadForEmployee(claims.userId(), employeeId, type, expiresAt, file));
    }

    // moves the applicant's own file to the Trash
    @DeleteMapping("/user/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void trashOwn(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        documentService.trashOwn(claims.userId(), id);
    }

    @DeleteMapping("/documents/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void trashAny(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        documentService.trashAny(claims.userId(), id);
    }

    @GetMapping("/documents/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<byte[]> downloadAny(@PathVariable UUID id,
                                              @AuthenticationPrincipal TokenClaims claims) {
        return pdf(documentService.downloadAny(id, claims.userId()));
    }

    private ResponseEntity<byte[]> pdf(DocumentFile f) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(f.fileName()).build().toString())
                .body(f.bytes());
    }
}