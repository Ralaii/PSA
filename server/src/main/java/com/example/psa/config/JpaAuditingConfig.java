package com.example.psa.config;

import com.example.psa.security.CurrentUser;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Fills @CreatedBy/@LastModifiedBy with the signed-in username and
 * @CreatedDate/@LastModifiedDate with the current time.
 * With no signed-in user (seeders, jobs) the *_by columns stay NULL.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {

    @Bean
    public AuditorAware<String> auditorProvider() {
        return CurrentUser::username;
    }
}
