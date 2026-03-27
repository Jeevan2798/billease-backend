package com.shop.billing.configuration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Runs on startup in 'prod' profile and FAILS HARD if insecure defaults are detected.
 *
 * This prevents the classic mistake of deploying to production with dev secrets.
 * The application will refuse to start if:
 *   - JWT secret is the default placeholder
 *   - DB password is the placeholder
 *   - Swagger is enabled (should be off in prod)
 */
@Component
@Profile("prod")
@Slf4j
public class StartupSecurityValidator {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    @Value("${springdoc.api-docs.enabled:false}")
    private boolean swaggerEnabled;

    @EventListener(ApplicationReadyEvent.class)
    public void validate() {
        log.info("Running production security validation...");
        boolean failed = false;

        if (jwtSecret.contains("INSECURE") || jwtSecret.contains("CHANGE_ME") || jwtSecret.length() < 32) {
            log.error("SECURITY VIOLATION: JWT secret is insecure or too short (min 32 chars). " +
                      "Set JWT_SECRET environment variable: openssl rand -hex 32");
            failed = true;
        }

        if ("changeme".equals(dbPassword) || "your_strong_password_here".equals(dbPassword)) {
            log.error("SECURITY VIOLATION: Database password is a placeholder. " +
                      "Set DB_PASS environment variable.");
            failed = true;
        }

        if (swaggerEnabled) {
            log.error("SECURITY VIOLATION: Swagger/OpenAPI is enabled in production. " +
                      "Set springdoc.api-docs.enabled=false");
            failed = true;
        }

        if (failed) {
            log.error("Production security validation FAILED. Fix the above issues before deploying.");
            throw new IllegalStateException(
                "Production startup aborted: insecure configuration detected. Check logs for details.");
        }

        log.info("Production security validation passed ✅");
        log.info("JWT secret length: {} chars", jwtSecret.length());
        log.info("Swagger: disabled ✅");
        log.info("Application is ready to serve production traffic.");
    }
}
