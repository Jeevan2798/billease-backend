package com.shop.billing.configuration;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;

/**
 * PostgreSQL DataSource configuration (active when profile = "prod").
 *
 * HikariCP is Spring Boot's default pool. Key settings explained:
 *
 *  maximumPoolSize   — max simultaneous DB connections.
 *                      For a small shop: 10 is plenty.
 *  minimumIdle       — connections kept alive even when idle.
 *  connectionTimeout — how long to wait for a free connection before throwing.
 *  idleTimeout       — how long an idle connection lives before being closed.
 *  maxLifetime       — total connection lifespan (keep below DB's wait_timeout).
 *
 * To activate: run with --spring.profiles.active=prod
 * Or set SPRING_PROFILES_ACTIVE=prod in your environment / AWS.
 */
@Configuration
@Profile("prod")
public class DatabaseConfig {

    @Value("${spring.datasource.url}")
    private String url;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @Bean
    public DataSource dataSource() {
        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("org.postgresql.Driver");

        // Pool sizing
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(3);

        // Timeouts (milliseconds)
        config.setConnectionTimeout(30_000);   // 30 seconds
        config.setIdleTimeout(600_000);         // 10 minutes
        config.setMaxLifetime(1_800_000);        // 30 minutes

        // Connection health check query
        config.setConnectionTestQuery("SELECT 1");
        config.setPoolName("BillingHikariPool");

        // Performance: cache prepared statements at driver level
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");

        return new HikariDataSource(config);
    }
}
