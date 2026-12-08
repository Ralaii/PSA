package com.example.psa.config;

import com.example.psa.exception.RedisCacheErrorHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

import java.time.Duration;

@Configuration
@EnableCaching
@RequiredArgsConstructor
public class CacheConfig implements CachingConfigurer {
    private final RedisCacheErrorHandler redisCacheErrorHandler;

    @Override
    public CacheErrorHandler errorHandler() {
        return redisCacheErrorHandler;
    }

    @Bean
    RedisCacheManagerBuilderCustomizer cacheTtls() {
        return builder -> builder.withCacheConfiguration("jobPostingList",
                RedisCacheConfiguration
                        .defaultCacheConfig(getClass().getClassLoader())
                        .entryTtl(Duration.ofMinutes(2)));
    }
}
