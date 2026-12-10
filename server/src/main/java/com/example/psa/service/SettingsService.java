package com.example.psa.service;

import com.example.psa.exception.BadRequestException;
import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditDiff;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.UpdateCoeSettingsRequest;
import com.example.psa.dto.response.settings.CoeFooterLogoResponse;
import com.example.psa.dto.response.settings.CoeSettingsResponse;
import com.example.psa.entity.CoeFooterLogo;
import com.example.psa.entity.CoeSettings;
import com.example.psa.repository.CoeFooterLogoRepository;
import com.example.psa.repository.CoeSettingsRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.type.TypeReference;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SettingsService {
    private final CoeSettingsRepository coeSettingsRepository;
    private final CoeFooterLogoRepository footerLogoRepository;
    private final AuditService auditService;
    private final RedisCache redisCache;

    private static final String COE_SETTINGS_CACHE = "coeSettings";
    private static final String FOOTER_LOGO_CACHE = "coeFooterLogos";

    private static final long MAX_LOGO_BYTES = 1024 * 1024;
    private static final String FOOTER_LOGO = "COE_FOOTER_LOGO";

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public CoeSettingsResponse getCoeSettings() {
        return cachedCoeSettings();
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public CoeSettingsResponse updateCoeSettings(UUID actorUserId, UpdateCoeSettingsRequest req) {
        CoeSettings s = load();
        CoeSettingsResponse before = CoeSettingsResponse.from(s);
        req.applyTo(s);

        Map<String, Object> changes = AuditDiff.between(before, CoeSettingsResponse.from(s), Set.of());
        if (changes.isEmpty()) return before;

        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "COE_SETTINGS", null, changes));
        redisCache.evictAllAfterCommit(COE_SETTINGS_CACHE);
        return CoeSettingsResponse.from(coeSettingsRepository.saveAndFlush(s));
    }

    /**
     * For the COE renderer. Works before a signatory is set: the COE then prints a blank line
     * to sign over, so it can still be previewed (and signed by hand) right after setup.
     */
    @Transactional(readOnly = true)
    public CoeSettingsResponse coeSignatory() {
        return cachedCoeSettings();
    }

    // ---- COE footer logos (left side of the footer) ----

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public List<CoeFooterLogoResponse> listFooterLogos() {
        return redisCache.getOrLoad(
                FOOTER_LOGO_CACHE,
                "all",
                new TypeReference<List<CoeFooterLogoResponse>>() {},
                RedisCache.REFERENCE_TTL,
                () -> footerLogoRepository.findAllByOrderByIsDefaultDescNameAsc().stream()
                        .map(CoeFooterLogoResponse::from)
                        .toList()
        );
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public CoeFooterLogoResponse addFooterLogo(UUID actorUserId, String name, boolean makeDefault, MultipartFile file) {
        String clean = name == null ? "" : name.trim().replaceAll("\\s+", " ");
        if (clean.isEmpty()) throw new BadRequestException("Logo name is required.");
        if (clean.length() > 100) throw new BadRequestException("Logo name is too long (max 100).");
        if (footerLogoRepository.existsByNameIgnoreCase(clean)) {
            throw new BadRequestException("A footer logo named \"" + clean + "\" already exists.");
        }
        if (file == null || file.isEmpty()) throw new BadRequestException("Choose an image file.");
        if (file.getSize() > MAX_LOGO_BYTES) throw new BadRequestException("The logo must be 1 MB or smaller.");

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the uploaded logo.", e);
        }

        // first logo becomes the default so the COE form always has one preselected
        boolean asDefault = makeDefault || footerLogoRepository.count() == 0;
        if (asDefault) footerLogoRepository.clearDefault();

        CoeFooterLogo logo = new CoeFooterLogo();
        logo.setName(clean);
        logo.setMimeType(imageType(data));
        logo.setData(data);
        logo.setDefault(asDefault);
        logo = footerLogoRepository.saveAndFlush(logo);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("name", clean);
        details.put("isDefault", asDefault);
        auditService.log(actorUserId, new AuditEntry(AuditAction.CREATE, FOOTER_LOGO, logo.getId(), details));
        redisCache.evictAllAfterCommit(FOOTER_LOGO_CACHE);
        return CoeFooterLogoResponse.from(logo);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public void setDefaultFooterLogo(UUID actorUserId, UUID id) {
        CoeFooterLogo logo = findFooterLogo(id);
        if (logo.isDefault()) return;
        footerLogoRepository.clearDefault();
        logo = findFooterLogo(id); // re-read: clearDefault detached the old instance
        logo.setDefault(true);
        footerLogoRepository.saveAndFlush(logo);
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, FOOTER_LOGO, id,
                Map.of("name", logo.getName(), "isDefault", true)));
        redisCache.evictAllAfterCommit(FOOTER_LOGO_CACHE);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public void deleteFooterLogo(UUID actorUserId, UUID id) {
        CoeFooterLogo logo = findFooterLogo(id);
        footerLogoRepository.delete(logo);
        footerLogoRepository.flush();
        auditService.log(actorUserId, new AuditEntry(AuditAction.DELETE, FOOTER_LOGO, id,
                Map.of("name", logo.getName())));
        redisCache.evictAllAfterCommit(FOOTER_LOGO_CACHE);
    }

    /** For the COE renderer: the chosen logo, else the default, else none (left slot stays empty). */
    @Transactional(readOnly = true)
    public CoeFooterLogoResponse resolveFooterLogo(UUID id) {
        return redisCache.getOrLoad(
                FOOTER_LOGO_CACHE,
                id == null ? "default" : id.toString(),
                new TypeReference<CoeFooterLogoResponse>() {},
                RedisCache.REFERENCE_TTL,
                () -> id != null
                        ? CoeFooterLogoResponse.from(findFooterLogo(id))
                        : footerLogoRepository.findFirstByIsDefaultTrue().map(CoeFooterLogoResponse::from).orElse(null)
        );
    }

    private CoeFooterLogo findFooterLogo(UUID id) {
        return footerLogoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Footer logo not found: " + id));
    }

    /** Only what the PDF renderer can draw, checked by content rather than the file name. */
    private static String imageType(byte[] d) {
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') return "image/png";
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) return "image/jpeg";
        throw new BadRequestException("Only PNG or JPEG images are allowed.");
    }

    private CoeSettingsResponse cachedCoeSettings() {
        return redisCache.getOrLoad(
                COE_SETTINGS_CACHE,
                "1",
                new TypeReference<CoeSettingsResponse>() {},
                RedisCache.REFERENCE_TTL,
                () -> CoeSettingsResponse.from(load())
        );
    }

    /**
     * The settings row, or the V10 defaults when it's missing (data wiped or restored without
     * it), so Settings and the COE preview still work. Saving the settings recreates the row.
     */
    private CoeSettings load() {
        return coeSettingsRepository.findById(CoeSettings.ID).orElseGet(() -> {
            log.warn("coe_settings row is missing; using the defaults until the settings are saved");
            return CoeSettings.defaults();
        });
    }
}
