package com.shop.billing.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables @Async (for AuditLogService) and @Scheduled (for RefreshTokenService cleanup).
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {
}
