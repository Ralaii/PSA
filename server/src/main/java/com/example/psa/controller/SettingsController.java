package com.example.psa.controller;

import com.example.psa.dto.request.UpdateCoeSettingsRequest;
import com.example.psa.dto.response.settings.CoeFooterLogoResponse;
import com.example.psa.dto.response.settings.CoeSettingsResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.SettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingsController {
    private final SettingsService settingsService;

    @GetMapping("/coe")
    public CoeSettingsResponse getCoeSettings() {
        return settingsService.getCoeSettings();
    }

    @PutMapping("/coe")
    public CoeSettingsResponse updateCoeSettings(@Valid @RequestBody UpdateCoeSettingsRequest request,
                                                 @AuthenticationPrincipal TokenClaims claims) {
        return settingsService.updateCoeSettings(claims.userId(), request);
    }

    // Left logo of the COE footer: the masterlist the COE form picks from.
    @GetMapping("/coe/footer-logos")
    public List<CoeFooterLogoResponse> listFooterLogos() {
        return settingsService.listFooterLogos();
    }

    @PostMapping(value = "/coe/footer-logos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CoeFooterLogoResponse addFooterLogo(@RequestParam("name") String name,
                                               @RequestParam(value = "makeDefault", defaultValue = "false") boolean makeDefault,
                                               @RequestPart("file") MultipartFile file,
                                               @AuthenticationPrincipal TokenClaims claims) {
        return settingsService.addFooterLogo(claims.userId(), name, makeDefault, file);
    }

    @PutMapping("/coe/footer-logos/{id}/default")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setDefaultFooterLogo(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        settingsService.setDefaultFooterLogo(claims.userId(), id);
    }

    @DeleteMapping("/coe/footer-logos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFooterLogo(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        settingsService.deleteFooterLogo(claims.userId(), id);
    }
}
