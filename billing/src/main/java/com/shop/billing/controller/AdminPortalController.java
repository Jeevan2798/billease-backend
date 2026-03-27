package com.shop.billing.controller;

import com.shop.billing.dto.request.*;
import com.shop.billing.dto.response.*;
import com.shop.billing.service.AdminPortalService;
import com.shop.billing.repository.AuditLogRepository;
import com.shop.billing.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin Portal — all endpoints require SUPER_ADMIN role.
 * userId is read from the validated JWT token (set by JwtAuthFilter),
 * NOT from request parameters. This prevents privilege escalation.
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminPortalController {

    private final AdminPortalService  adminPortalService;
    private final AuditLogRepository   auditLogRepository;

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<AdminPortalStatsResponse>> getStats(HttpServletRequest req) {
        Long uid = jwtUserId(req);
        return ResponseEntity.ok(ApiResponse.success(adminPortalService.getStats(uid)));
    }

    @GetMapping("/shops")
    public ResponseEntity<ApiResponse<List<ShopWithAdminResponse>>> getAllShops(HttpServletRequest req) {
        Long uid = jwtUserId(req);
        return ResponseEntity.ok(ApiResponse.success(adminPortalService.getAllShops(uid)));
    }

    @PostMapping("/shops")
    public ResponseEntity<ApiResponse<ShopWithAdminResponse>> createShopWithAdmin(
            @Valid @RequestBody CreateShopWithAdminRequest body, HttpServletRequest req) {
        body.setRequestedByUserId(jwtUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Shop and admin created",
                        adminPortalService.createShopWithAdmin(body)));
    }

    @PatchMapping("/shops/{shopId}/status")
    public ResponseEntity<ApiResponse<ShopWithAdminResponse>> toggleShopStatus(
            @PathVariable Long shopId,
            @RequestParam boolean active,
            HttpServletRequest req) {
        Long uid = jwtUserId(req);
        return ResponseEntity.ok(ApiResponse.success(
                "Shop " + (active ? "activated" : "deactivated"),
                adminPortalService.toggleShopStatus(shopId, active, uid)));
    }

    @GetMapping("/shops/{shopId}/users")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getUsersForShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        Long uid = jwtUserId(req);
        return ResponseEntity.ok(ApiResponse.success(
                adminPortalService.getUsersForShop(shopId, uid)));
    }

    @PostMapping("/users")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @Valid @RequestBody UserRequest body, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User created",
                        adminPortalService.createUserForShop(body, jwtUserId(req))));
    }

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<ApiResponse<UserResponse>> toggleUserStatus(
            @PathVariable Long userId,
            @RequestParam boolean active,
            HttpServletRequest req) {
        Long uid = jwtUserId(req);
        return ResponseEntity.ok(ApiResponse.success(
                "User " + (active ? "activated" : "deactivated"),
                adminPortalService.toggleUserStatus(userId, active, uid)));
    }

    @PatchMapping("/users/{userId}/password")
    public ResponseEntity<ApiResponse<UserResponse>> resetPassword(
            @PathVariable Long userId,
            @Valid @RequestBody com.shop.billing.dto.request.ResetPasswordRequest body,
            HttpServletRequest req) {
        Long uid = jwtUserId(req);
        return ResponseEntity.ok(ApiResponse.success("Password reset",
                adminPortalService.resetPassword(userId, body.getNewPassword(), uid)));
    }

    private Long jwtUserId(HttpServletRequest req) {
        return SecurityContext.requireUserId(req);
    }

    /** Recent audit logs — last 200 events */
    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<java.util.List<AuditLog>>> getAuditLogs(
            @RequestParam(defaultValue = "0")   int page,
            @RequestParam(defaultValue = "100") int size,
            @RequestParam(required = false)     Long shopId,
            HttpServletRequest req) {
        Long uid = com.shop.billing.security.SecurityContext.requireUserId(req);
        adminPortalService.getStats(uid); // role check reuse — requireSuperAdmin inside
        Page<AuditLog> result = shopId != null
            ? auditLogRepository.findByShopIdOrderByCreatedAtDesc(shopId, PageRequest.of(page, size))
            : auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success(result.getContent()));
    }
}
