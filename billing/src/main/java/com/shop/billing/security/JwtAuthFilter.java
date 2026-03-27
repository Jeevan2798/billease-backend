package com.shop.billing.security;

import com.shop.billing.dto.response.ApiResponse;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * JWT Authentication Filter.
 *
 * Validates Bearer token on every request except public endpoints.
 * Stores parsed claims in request attributes so controllers/services
 * can trust them without hitting the DB on every call.
 *
 * Public (no token required):
 *   POST /api/auth/login
 *   POST /api/auth/refresh
 *   GET  /swagger-ui/**
 *   GET  /api-docs/**
 *   GET  /h2-console/**   (dev only)
 */
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/shops/active-names",  // login page dropdown — no token needed
            "/actuator/health"             // AWS ALB health check
    );

    private static final Set<String> PUBLIC_PREFIXES = Set.of(
            "/swagger-ui",
            "/api-docs",
            "/h2-console"
    );

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Always pass OPTIONS preflight requests through — CORS filter handles them
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String path = request.getRequestURI();
        if (PUBLIC_PATHS.contains(path)) return true;
        return PUBLIC_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            rejectUnauthorized(response, "Missing or malformed Authorization header. Expected: Bearer <token>");
            return;
        }

        String token = authHeader.substring(7);

        try {
            if (!jwtUtil.isTokenValid(token)) {
                rejectUnauthorized(response, "Invalid or expired access token. Please login again.");
                return;
            }

            request.setAttribute("jwt_userId", jwtUtil.getUserId(token));
            request.setAttribute("jwt_role",   jwtUtil.getRole(token));
            request.setAttribute("jwt_shopId", jwtUtil.getShopId(token));

            chain.doFilter(request, response);

        } catch (JwtException e) {
            rejectUnauthorized(response, "Token validation failed: " + e.getMessage());
        }
    }

    private void rejectUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(jsonError(message));
    }

    /** Writes a minimal JSON error without any Jackson dependency. */
    static String jsonError(String message) {
        String escaped = message.replace("\"", "\\\"");
        return "{\"success\":false,\"message\":\"" + escaped + "\",\"data\":null}";
    }
}
