package com.example.psa.service;

import com.example.psa.exception.RedisCacheErrorHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class RedisCache {
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final RedisCacheErrorHandler errorHandler;

    public <T> T getOrLoad(String cacheName, String key, TypeReference<T> typeRef, Duration ttl, Supplier<T> dbFallback) {
        String fullKey = cacheName + "::" + key;

        try {
            String json = redis.opsForValue().get(fullKey);
            if (json != null) {
                return objectMapper.readValue(json, typeRef);
            }
        } catch (Exception e) {
            errorHandler.handleManualError("GET", new RuntimeException (e), cacheName, key);
        }

        T freshData = dbFallback.get();

        if (freshData != null) {
            try {
                String json = objectMapper.writeValueAsString(freshData);
                redis.opsForValue().set(fullKey, json, ttl);
            } catch (Exception e) {
                errorHandler.handleManualError("PUT", new RuntimeException (e), cacheName, key);
            }
        }
        return freshData;
    }

    public void evictAllAfterCommit(String... cacheNames) {
        Runnable evict = () -> {
            for (String cacheName : cacheNames) {
                evictAll(cacheName);
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evict.run();
                }
            });
        } else {
            evict.run();
        }
    }

    private void evictAll(String cacheName) {
        try {
            List<String> keys = new ArrayList<>();
            ScanOptions options = ScanOptions.scanOptions()
                    .match(cacheName + "::*")
                    .count(100)
                    .build();
            try (Cursor<String> cursor = redis.scan(options)) {
                cursor.forEachRemaining(keys::add);
            }
            if (!keys.isEmpty()) {
                redis.delete(keys);
            }
        } catch (Exception e) {
            errorHandler.handleManualError("EVICT", new RuntimeException(e), cacheName, "*");
        }
    }


}
