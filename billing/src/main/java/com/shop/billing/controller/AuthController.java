package com.shop.billing.controller;

import com.shop.billing.dto.request.*;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.AuthResponse;
import com.shop.billing.service.AuthService;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/login
     * Public endpoint — no JWT required.
     * Returns access token + refresh token on success.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.success("Login successful",
                authService.login(request, getClientIp(httpRequest))));
    }

    /**
     * POST /api/auth/refresh
     * Public endpoint — no JWT required (used when access token is expired).
     * Rotates the refresh token on every use.
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Token refreshed",
                authService.refresh(request.getRefreshToken())));
    }

    /**
     * POST /api/auth/logout
     * Requires valid JWT. Revokes the provided refresh token.
     * Pass logoutAll=true to revoke all sessions (all devices).
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody LogoutRequest request,
            HttpServletRequest httpRequest) {

        Long userId = SecurityContext.requireUserId(httpRequest);

        if (request.isLogoutAll()) {
            authService.logoutAll(userId, getClientIp(httpRequest));
        } else {
            authService.logout(userId, request.getRefreshToken(), getClientIp(httpRequest));
        }
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully"));
    }

    /**
     * POST /api/auth/change-password
     * Requires valid JWT. User changes their own password.
     * Revokes all refresh tokens — forces re-login on all devices.
     */
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest) {

        Long userId = SecurityContext.requireUserId(httpRequest);
        authService.changePassword(userId,
                request.getCurrentPassword(),
                request.getNewPassword(),
                getClientIp(httpRequest));

        return ResponseEntity.ok(ApiResponse.success("Password changed successfully. Please login again on all devices."));
    }

    private String getClientIp(HttpServletRequest request) {
        // Check headers in priority order for proxy/load-balancer environments
        for (String header : new String[]{"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP"}) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
                return ip.split(",")[0].trim(); // X-Forwarded-For may be a comma-separated list
            }
        }
        return request.getRemoteAddr();
    }
}
