package com.businessbook.backend.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Active les tâches périodiques ({@code @Scheduled}). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
