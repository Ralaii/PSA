package com.example.psa.pdf;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CoeLogoResolver {
    private static final String DIR = "pdf-assets/";

    private static final Map<String, String> MIME_TYPES = Map.of(
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "gif", "image/gif"
    );

    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public String headerLeft() {
        return load("psa-logo.png");
    }

    public String headerRight() {
        return load("bagong-pilipinas-logo.png");
    }

    /** Fixed right-hand footer logo. The left one is chosen per COE (see coe_footer_logos). */
    public String footerQr() {
        return load("psa-qr-logo.jpg");
    }

    private String load(String file) {
        return cache.computeIfAbsent(file, f -> {
            try (InputStream in = new ClassPathResource(DIR + f).getInputStream()) {
                return "data:" + mimeType(f) + ";base64,"
                        + Base64.getEncoder().encodeToString(in.readAllBytes());
            } catch (IOException e) {
                throw new IllegalStateException("Could not load logo: " + DIR + f, e);
            }
        });
    }

    private String mimeType(String file) {
        int dot = file.lastIndexOf('.');
        String ext = dot >= 0 ? file.substring(dot + 1).toLowerCase() : "";
        String type = MIME_TYPES.get(ext);
        if (type == null) {
            throw new IllegalArgumentException("Unsupported logo type: " + file);
        }
        return type;
    }
}