package com.shop.billing.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT access token utility.
 *
 * Access token  — 8 hours (full business day), carries userId + role + shopId
 * Refresh token — random UUID stored in DB (not a JWT), 7 days
 *
 * Claims:
 *   sub  = userId (String)
 *   role = SUPER_ADMIN | ADMIN | STAFF
 *   sid  = shopId (Long, absent for SUPER_ADMIN)
 */
@Slf4j
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long accessTokenMs;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-expiry-ms}") long accessTokenMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenMs = accessTokenMs;
    }

    public String generateAccessToken(Long userId, String role, Long shopId) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + accessTokenMs);

        JwtBuilder builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key);

        if (shopId != null) builder.claim("sid", shopId);
        return builder.compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Long getUserId(String token) {
        return Long.parseLong(parseToken(token).getSubject());
    }

    public String getRole(String token) {
        return parseToken(token).get("role", String.class);
    }

    public Long getShopId(String token) {
        return parseToken(token).get("sid", Long.class);
    }

    public boolean isTokenValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT: {}", e.getMessage());
            return false;
        }
    }

    public long getAccessTokenExpiryMs() { return accessTokenMs; }
}
