package com.shop.billing.service;

import com.shop.billing.dto.request.LoginRequest;
import com.shop.billing.dto.response.AuthResponse;
import com.shop.billing.entity.RefreshToken;
import com.shop.billing.entity.User;
import com.shop.billing.exception.AccessDeniedException;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.UserRepository;
import com.shop.billing.repository.ShopRepository;
import com.shop.billing.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository      userRepository;
    private final ShopRepository      shopRepository;
    private final JwtUtil             jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final AuditLogService     auditLogService;

    @Value("${app.security.max-login-attempts:5}")
    private int maxLoginAttempts;

    @Value("${app.security.lock-duration-minutes:15}")
    private int lockDurationMinutes;

    // ── Login ─────────────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse login(LoginRequest req, String ipAddress) {
        if (req == null) throw new IllegalArgumentException("Login request cannot be null");
        if (req.getUsername() == null || req.getUsername().isBlank())
            throw new com.shop.billing.exception.BusinessException("Username is required");

        // Look up user — use a generic error message to prevent username enumeration
        User user = userRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> {
                    auditLogService.logAuth("LOGIN_FAIL",
                            "Login attempt for unknown username: " + req.getUsername(),
                            null, req.getUsername(), ipAddress);
                    return new AccessDeniedException("Invalid username or password.");
                });

        // Check account lock
        if (user.getLockedUntil() != null && LocalDateTime.now().isBefore(user.getLockedUntil())) {
            long minutesLeft = java.time.Duration.between(LocalDateTime.now(), user.getLockedUntil()).toMinutes() + 1;
            auditLogService.logAuth("LOGIN_FAIL",
                    "Login attempt on locked account",
                    user.getId(), user.getUsername(), ipAddress);
            throw new AccessDeniedException(
                    "Account is temporarily locked due to too many failed attempts. " +
                    "Try again in " + minutesLeft + " minute(s).");
        }

        // Check active status
        if (!user.isActive()) {
            throw new AccessDeniedException("Your account has been deactivated. Contact your admin.");
        }

        // Verify password (BCrypt)
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            handleFailedLogin(user, ipAddress);
            throw new AccessDeniedException("Invalid username or password.");
        }

        // Shop validation for shop-level users — must match by shop name
        if (user.getShop() != null) {
            if (req.getShopName() != null && !req.getShopName().isBlank()) {
                if (!user.getShop().getName().equalsIgnoreCase(req.getShopName().trim())) {
                    handleFailedLogin(user, ipAddress);
                    throw new AccessDeniedException("This account does not belong to shop '" + req.getShopName() + "'.");
                }
            } else if (req.getShopId() != null && !user.getShop().getId().equals(req.getShopId())) {
                handleFailedLogin(user, ipAddress);
                throw new AccessDeniedException("This account does not belong to the selected shop.");
            }
        }

        // Success — reset failed attempts, record login
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        // Issue tokens
        String accessToken = jwtUtil.generateAccessToken(
                user.getId(),
                user.getRole().name(),
                user.getShop() != null ? user.getShop().getId() : null);

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        log.info("Login success: user={} role={} ip={}", user.getUsername(), user.getRole(), ipAddress);
        auditLogService.logAuth("LOGIN_SUCCESS",
                "Successful login from " + ipAddress,
                user.getId(), user.getUsername(), ipAddress);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .expiresInMs(jwtUtil.getAccessTokenExpiryMs())
                .userId(user.getId())
                .name(user.getName())
                .username(user.getUsername())
                .role(user.getRole())
                .shopId(user.getShop() != null ? user.getShop().getId() : null)
                .shopName(user.getShop() != null ? user.getShop().getName() : null)
                .build();
    }

    // ── Refresh token ─────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse refresh(String refreshTokenStr) {
        log.debug("Token refresh requested");
        RefreshToken refreshToken = refreshTokenService.findValidToken(refreshTokenStr)
                .orElseThrow(() -> new AccessDeniedException(
                        "Refresh token is invalid, expired, or already used. Please login again."));

        User user = refreshToken.getUser();

        if (!user.isActive()) {
            refreshTokenService.revokeToken(refreshToken);
            throw new AccessDeniedException("Your account has been deactivated.");
        }

        // Rotate — revoke old, issue new
        refreshTokenService.revokeToken(refreshToken);
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user);

        String accessToken = jwtUtil.generateAccessToken(
                user.getId(),
                user.getRole().name(),
                user.getShop() != null ? user.getShop().getId() : null);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(newRefreshToken.getToken())
                .expiresInMs(jwtUtil.getAccessTokenExpiryMs())
                .userId(user.getId())
                .name(user.getName())
                .username(user.getUsername())
                .role(user.getRole())
                .shopId(user.getShop() != null ? user.getShop().getId() : null)
                .shopName(user.getShop() != null ? user.getShop().getName() : null)
                .build();
    }

    // ── Logout ────────────────────────────────────────────────────────────────

    @Transactional
    public void logout(Long userId, String refreshTokenStr, String ipAddress) {
        log.info("Logout request for userId={}", userId);
        if (userId == null) throw new IllegalArgumentException("userId cannot be null");
        // Revoke the specific refresh token provided
        refreshTokenService.findValidToken(refreshTokenStr)
                .ifPresent(refreshTokenService::revokeToken);

        // Log it
        userRepository.findById(userId).ifPresent(u ->
                auditLogService.logAuth("LOGOUT",
                        "User logged out",
                        u.getId(), u.getUsername(), ipAddress));
    }

    /** Logout from ALL devices — revokes every refresh token for this user */
    @Transactional
    public void logoutAll(Long userId, String ipAddress) {
        refreshTokenService.revokeAllForUser(userId);
        userRepository.findById(userId).ifPresent(u ->
                auditLogService.logAuth("LOGOUT",
                        "User logged out from all devices",
                        u.getId(), u.getUsername(), ipAddress));
    }

    // ── Password change (by user themselves) ─────────────────────────────────

    @Transactional
    public void changePassword(Long userId, String currentPassword,
                               String newPassword, String ipAddress) {
        if (userId == null) throw new IllegalArgumentException("userId cannot be null");
        if (currentPassword == null || currentPassword.isBlank())
            throw new com.shop.billing.exception.BusinessException("Current password is required");
        if (newPassword == null || newPassword.length() < 8)
            throw new com.shop.billing.exception.BusinessException("New password must be at least 8 characters");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new AccessDeniedException("Current password is incorrect.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Invalidate all refresh tokens — force re-login on all devices
        refreshTokenService.revokeAllForUser(userId);

        auditLogService.logAuth("PASSWORD_CHANGE",
                "User changed their own password",
                user.getId(), user.getUsername(), ipAddress);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void handleFailedLogin(User user, String ipAddress) {
        int attempts = user.getFailedLoginAttempts() + 1;
        log.warn("Failed login attempt: user={} attempts={} ip={}", user.getUsername(), attempts, ipAddress);
        user.setFailedLoginAttempts(attempts);

        if (attempts >= maxLoginAttempts) {
            user.setLockedUntil(LocalDateTime.now().plusMinutes(lockDurationMinutes));
            userRepository.save(user);
            log.warn("Account locked: user={} ip={} until={}", user.getUsername(), ipAddress, user.getLockedUntil());
            auditLogService.logAuth("LOGIN_FAIL",
                    "Account locked after " + attempts + " failed attempts",
                    user.getId(), user.getUsername(), ipAddress);
        } else {
            userRepository.save(user);
            auditLogService.logAuth("LOGIN_FAIL",
                    "Failed login attempt " + attempts + "/" + maxLoginAttempts,
                    user.getId(), user.getUsername(), ipAddress);
        }
    }
}
