package com.example.psa.controller;

import com.example.psa.dto.request.TrashIdsRequest;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.document.DocumentFile;
import com.example.psa.dto.response.trash.TrashResultResponse;
import com.example.psa.dto.response.trash.TrashedDocumentResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.TrashService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/trash")
@RequiredArgsConstructor
public class AdminTrashController {
    private final TrashService trashService;

    @GetMapping("/documents")
    public PageResponse<TrashedDocumentResponse> list(@RequestParam(required = false) String q,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "25") int size) {
        return trashService.listDocuments(q, page, size);
    }

    @GetMapping("/documents/{id}/file")
    public ResponseEntity<byte[]> preview(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        DocumentFile f = trashService.preview(claims.userId(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(f.fileName()).build().toString())
                .body(f.bytes());
    }

    @PostMapping("/documents/restore")
    public TrashResultResponse restore(@Valid @RequestBody TrashIdsRequest request,
                                       @AuthenticationPrincipal TokenClaims claims) {
        return trashService.restore(claims.userId(), request.ids());
    }

    // delete for good: the row and the stored file
    @PostMapping("/documents/purge")
    public TrashResultResponse purge(@Valid @RequestBody TrashIdsRequest request,
                                     @AuthenticationPrincipal TokenClaims claims) {
        return trashService.purge(claims.userId(), request.ids());
    }

    // Empty trash
    @DeleteMapping("/documents")
    public TrashResultResponse empty(@AuthenticationPrincipal TokenClaims claims) {
        return trashService.emptyTrash(claims.userId());
    }
}
