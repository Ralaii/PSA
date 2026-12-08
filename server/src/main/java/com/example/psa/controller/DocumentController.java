package com.example.psa.controller;

import com.example.psa.dto.response.common.CreatedResponse;
import com.example.psa.dto.response.document.DocumentFile;
import com.example.psa.dto.response.document.DocumentResponse;
import com.example.psa.enums.DocumentType;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/document")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class DocumentController {
    private final DocumentService documentService;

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