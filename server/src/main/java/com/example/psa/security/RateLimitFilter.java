package com.example.psa.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Set;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int GENERAL_LIMIT_PER_MINUTE = 100;
    private static final int AUTH_LIMIT_PER_MINUTE = 5;

    // Endpoints that get the tighter limit (credential stuffing / signup abuse).
    private static final Set<String> STRICT_PATHS = Set.of("/api/auth/login", "/api/auth/token", "/api/auth/register");
    // invite links: preview + accept, so tokens can't be guessed quickly
    private static final String STRICT_PREFIX = "/api/auth/invitations/";

    // Idle entries are evicted, and the size is capped, so the map can't grow forever.
    private final Cache<String, Bucket> generalBuckets = newCache();
    private final Cache<String, Bucket> authBuckets = newCache();

    static final String PROXY_SECRET_HEADER = "X-Proxy-Secret";

    /*
     * Behind a proxy (the Cloudflare worker, nginx and so on) the remote address is the proxy,
     * so every user would share one bucket. clientIpHeader names the header the proxy puts the
     * real IP in. When proxySecret is set, that header is only believed if the proxy also sent
     * the secret, so a caller reaching the backend directly can't pick its own bucket.
     */
    private final String clientIpHeader;
    private final byte[] proxySecret;

    public RateLimitFilter(@Value("${app.ratelimit.client-ip-header:}") String clientIpHeader,
                           @Value("${app.ratelimit.proxy-secret:}") String proxySecret) {
        this.clientIpHeader = clientIpHeader == null ? "" : clientIpHeader.trim();
        this.proxySecret = proxySecret == null || proxySecret.isBlank()
                ? null
                : proxySecret.getBytes(StandardCharsets.UTF_8);
    }

    String clientIp(HttpServletRequest request) {
        if (clientIpHeader.isEmpty()) return request.getRemoteAddr();

        if (proxySecret != null) {
            String sent = request.getHeader(PROXY_SECRET_HEADER);
            if (sent == null || !MessageDigest.isEqual(proxySecret, sent.getBytes(StandardCharsets.UTF_8))) {
                return request.getRemoteAddr();
            }
        }

        String value = request.getHeader(clientIpHeader);
        if (value == null || value.isBlank()) return request.getRemoteAddr();
        // X-Forwarded-For style lists: the last entry is the one our proxy appended
        int comma = value.lastIndexOf(',');
        String ip = (comma >= 0 ? value.substring(comma + 1) : value).trim();
        return ip.isEmpty() ? request.getRemoteAddr() : ip;
    }

    private static Cache<String, Bucket> newCache() {
        return Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(10))
                .maximumSize(100_000)
                .build();
    }

    private static Bucket createBucket(int perMinute) {
        Bandwidth limit = Bandwidth.simple(perMinute, Duration.ofMinutes(1));
        return Bucket.builder().addLimit(limit).build();
    }


    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String ip = clientIp(request);

        String path = request.getServletPath();
        boolean strict = STRICT_PATHS.contains(path) || path.startsWith(STRICT_PREFIX)
                || path.startsWith("/api/auth/password/")
                || path.equals("/api/auth/email/resend") || path.startsWith("/api/auth/email/verify/");
        Bucket bucket = strict
                ? authBuckets.get(ip, k -> createBucket(AUTH_LIMIT_PER_MINUTE))
                : generalBuckets.get(ip, k -> createBucket(GENERAL_LIMIT_PER_MINUTE));

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            filterChain.doFilter(request, response);
            return;
        }

        long retryAfterSeconds = Math.max(1, Duration.ofNanos(probe.getNanosToWaitForRefill()).toSeconds());
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Too many requests, try again in "
                        + retryAfterSeconds + "s\"}");
    }
}