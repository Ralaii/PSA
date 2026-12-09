package com.example.psa.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled jobs (e.g. SessionPurgeJob). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
