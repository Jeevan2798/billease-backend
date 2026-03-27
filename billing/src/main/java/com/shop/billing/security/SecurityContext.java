package com.shop.billing.security;

import com.shop.billing.exception.AccessDeniedException;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Type-safe accessor for JWT claims stored in request attributes by JwtAuthFilter.
 *
 * Why request attributes instead of Spring SecurityContextHolder:
 *   - We use spring-security-crypto only (BCrypt) — not the full Spring Security stack.
 *   - Adding spring-boot-starter-security would enable HTTP Basic, form login, CSRF,
 *     and session management that we don't want.
 *   - The filter guarantees attributes are set before any controller is reached.
 *     If a request bypasses the filter (misconfiguration), requireUserId() throws —
 *     it never silently passes null.
 *
 * Usage in controllers:
 *   Long userId = SecurityContext.requireUserId(req);
 */
public final class SecurityContext {

    private SecurityContext() {}

    /**
     * Returns the authenticated user's ID.
     * Throws AccessDeniedException (HTTP 403) if not present — never returns null.
     * This makes filter misconfiguration fail loudly instead of silently.
     */
    public static Long requireUserId(HttpServletRequest req) {
        Object val = req.getAttribute("jwt_userId");
        if (val == null) {
            throw new AccessDeniedException(
                "Authentication required. No valid session found.");
        }
        return (Long) val;
    }

    /** Returns the authenticated user's role, or null if not present. */
    public static String getRole(HttpServletRequest req) {
        return (String) req.getAttribute("jwt_role");
    }

    /** Returns the authenticated user's shopId (null for SUPER_ADMIN). */
    public static Long getShopId(HttpServletRequest req) {
        return (Long) req.getAttribute("jwt_shopId");
    }
}
