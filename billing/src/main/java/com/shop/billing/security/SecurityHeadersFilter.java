package com.shop.billing.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Adds security response headers to every HTTP response.
 *
 * Covers:
 *  - X-Content-Type-Options   : prevents MIME sniffing
 *  - X-Frame-Options          : prevents clickjacking
 *  - X-XSS-Protection         : legacy XSS filter hint
 *  - Referrer-Policy          : limits referrer data leakage
 *  - Cache-Control            : prevents caching of API responses
 *  - Content-Security-Policy  : restricts resource loading (API only, no HTML)
 *
 * HSTS is intentionally excluded because the app runs on HTTP locally.
 * Add it when deploying with TLS.
 */
public class SecurityHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("X-XSS-Protection", "1; mode=block");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
        response.setHeader("Permissions-Policy", "geolocation=(), microphone=(), camera=()");

        // HSTS — force HTTPS on production. Skipped for localhost/dev.
        String host = request.getServerName();
        if (host != null && !host.equals("localhost") && !host.equals("127.0.0.1") && !host.startsWith("192.168.")) {
            response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
        }

        chain.doFilter(request, response);
    }
}
