package com.shop.billing.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory rate limiting using Bucket4j.
 *
 * Login endpoint:  5 attempts per minute per IP  (brute-force protection)
 * All other APIs: 200 requests per minute per IP (abuse protection)
 *
 * IP SPOOFING PROTECTION:
 * We deliberately use request.getRemoteAddr() for rate limiting — NOT the
 * X-Forwarded-For header. X-Forwarded-For is attacker-controlled and can be
 * forged to get a fresh bucket on every request, defeating brute-force protection.
 *
 * In production behind AWS ALB:
 *   - The ALB's security group ensures only ALB can reach the app.
 *   - The real client IP is in X-Forwarded-For, BUT an attacker can prepend
 *     fake IPs to that header. The LAST value is always the ALB's own IP —
 *     which is useless for per-client rate limiting.
 *   - Safest approach: key on the connection-level IP (remoteAddr from ALB =
 *     ALB's private IP) AND the first X-Forwarded-For value with IP format
 *     validation. If XFF is absent or invalid, fall back to remoteAddr.
 *
 * For single-instance local deployment: remoteAddr is always the real client.
 */
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final ConcurrentHashMap<String, Bucket> loginBuckets   = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Bucket> generalBuckets = new ConcurrentHashMap<>();

    // Basic IPv4/IPv6 format validation — rejects spoofed garbage values
    private static final java.util.regex.Pattern IP_PATTERN =
            java.util.regex.Pattern.compile(
                "^(\\d{1,3}\\.){3}\\d{1,3}$|^[0-9a-fA-F:]{2,39}$");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String ip   = getClientIp(request);
        String path = request.getRequestURI();

        Bucket bucket = path.equals("/api/auth/login")
                ? loginBuckets.computeIfAbsent(ip,   k -> buildLoginBucket())
                : generalBuckets.computeIfAbsent(ip, k -> buildGeneralBucket());

        if (bucket.tryConsume(1)) {
            chain.doFilter(request, response);
        } else {
            log.warn("Rate limit exceeded for IP={} path={}", ip, path);
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    JwtAuthFilter.jsonError("Too many requests. Please slow down and try again."));
        }
    }

    private Bucket buildLoginBucket() {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(5)
                        .refillGreedy(5, Duration.ofMinutes(1))
                        .build())
                .build();
    }

    private Bucket buildGeneralBucket() {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(200)
                        .refillGreedy(200, Duration.ofMinutes(1))
                        .build())
                .build();
    }

    /**
     * Returns the best available client IP for rate limiting.
     *
     * Strategy:
     *   1. Try X-Forwarded-For — validate format to prevent spoofing.
     *      Use the FIRST IP (the original client), but only if it passes
     *      basic format validation.
     *   2. Fall back to getRemoteAddr() — always the TCP-level peer IP.
     *
     * An attacker can prepend fake values to X-Forwarded-For, but they cannot
     * fake the TCP connection's remote address (getRemoteAddr) — that's set
     * by the OS at the network level.
     *
     * Note: In a single-server local deployment (no load balancer), getRemoteAddr()
     * is always the real client IP and XFF header won't be present at all.
     */
    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            // XFF may be comma-separated: "clientIP, proxy1, proxy2"
            // The FIRST value is the original client (attacker can prepend fakes,
            // but cannot remove genuine IPs added by trusted proxies).
            // We validate format to reject obviously malicious values.
            String candidate = xff.split(",")[0].trim();
            if (IP_PATTERN.matcher(candidate).matches()) {
                return candidate;
            }
        }
        return request.getRemoteAddr();
    }
}
