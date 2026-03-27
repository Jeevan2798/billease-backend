package com.shop.billing.configuration;

import com.shop.billing.security.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Registers the security filter chain in the correct order.
 *
 * Filter execution order (lowest number runs first):
 *   1  SecurityHeadersFilter   — add security headers to every response
 *   2  RequestSizeLimitFilter  — reject oversized payloads early
 *   3  RateLimitFilter         — drop abusive requests before any processing
 *   4  JwtAuthFilter           — validate Bearer token
 *
 * Filters are instantiated here (not via @Component) so there is exactly
 * ONE bean definition per filter — no duplicate bean conflicts.
 *
 * Only JwtAuthFilter needs a Spring bean (JwtUtil). The other three filters
 * have no external dependencies and are constructed directly.
 */
@Slf4j
@Configuration
public class SecurityConfig {

    @jakarta.annotation.PostConstruct
    public void logStartup() {
        log.info("Security filter chain initialized: CorsFilter → SecurityHeaders → RequestSizeLimit → RateLimit → JwtAuth");
    }

    @Bean
    public FilterRegistrationBean<SecurityHeadersFilter> securityHeadersFilterRegistration() {
        FilterRegistrationBean<SecurityHeadersFilter> reg =
                new FilterRegistrationBean<>(new SecurityHeadersFilter());
        reg.addUrlPatterns("/*");
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return reg;
    }

    @Bean
    public FilterRegistrationBean<RequestSizeLimitFilter> requestSizeLimitFilterRegistration() {
        FilterRegistrationBean<RequestSizeLimitFilter> reg =
                new FilterRegistrationBean<>(new RequestSizeLimitFilter());
        reg.addUrlPatterns("/api/*", "/admin/*");
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE + 1);
        return reg;
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration() {
        FilterRegistrationBean<RateLimitFilter> reg =
                new FilterRegistrationBean<>(new RateLimitFilter());
        reg.addUrlPatterns("/api/*", "/admin/*");
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE + 2);
        return reg;
    }

    @Bean
    public FilterRegistrationBean<JwtAuthFilter> jwtAuthFilterRegistration(JwtUtil jwtUtil) {
        FilterRegistrationBean<JwtAuthFilter> reg =
                new FilterRegistrationBean<>(new JwtAuthFilter(jwtUtil));
        reg.addUrlPatterns("/api/*", "/admin/*");
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE + 3);
        return reg;
    }
}
