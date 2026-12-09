package com.example.psa.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Counts failed sign-ins per username. After maxFailures within lockMinutes the username is
 * locked until the window ends, whatever IP the attempts come from (the per-IP rate limit
 * can't stop guessing spread over many IPs). In memory: a restart clears it.
 */
@Component
public class LoginAttemptService {
    private final int maxFailures;
    private final long lockMinutes;
    private final Cache<String, AtomicInteger> failures;

    public LoginAttemptService(@Value("${app.login.max-failures:5}") int maxFailures,
                               @Value("${app.login.lock-minutes:15}") long lockMinutes) {
        this.maxFailures = maxFailures;
        this.lockMinutes = lockMinutes;
        // the window starts at the first failure and is not extended by later ones
        this.failures = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(lockMinutes))
                .maximumSize(100_000)
                .build();
    }

    public boolean isLocked(String username) {
        AtomicInteger n = failures.getIfPresent(key(username));
        return n != null && n.get() >= maxFailures;
    }

    public void recordFailure(String username) {
        failures.get(key(username), k -> new AtomicInteger()).incrementAndGet();
    }

    public void reset(String username) {
        failures.invalidate(key(username));
    }

    public long lockMinutes() {
        return lockMinutes;
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
