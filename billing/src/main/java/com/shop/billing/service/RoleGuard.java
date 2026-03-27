package com.shop.billing.service;

import com.shop.billing.entity.User;
import com.shop.billing.enums.UserRole;
import com.shop.billing.exception.AccessDeniedException;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Central role-checking service.
 *
 * Role hierarchy:
 *   SUPER_ADMIN > ADMIN > STAFF
 *
 * SUPER_ADMIN — only exists in the admin portal. Can create/manage shops and their admins.
 *               SUPER_ADMIN accounts do NOT belong to any shop.
 * ADMIN       — shop owner. Full control within their own shop.
 * STAFF       — shop employee. Can bill and serve customers. Cannot manage the shop.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleGuard {

    private final UserRepository userRepository;

    /** Requires SUPER_ADMIN. Used by admin portal endpoints only. */
    public User requireSuperAdmin(Long requestedByUserId) {
        User user = findAndCheckActive(requestedByUserId);
        if (user.getRole() != UserRole.SUPER_ADMIN) {
            log.warn("Access denied: user={} required=SUPER_ADMIN actual={}", user.getUsername(), user.getRole());
            throw new AccessDeniedException(
                "Access denied. This action requires SUPER_ADMIN role. Current role: " + user.getRole());
        }
        return user;
    }

    /** Requires ADMIN (shop-level admin). Does NOT allow SUPER_ADMIN — they have no shop. */
    public User requireAdmin(Long requestedByUserId) {
        User user = findAndCheckActive(requestedByUserId);
        if (user.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException(
                "Access denied. This action requires ADMIN role. Current role: " + user.getRole());
        }
        return user;
    }

    /** Requires ADMIN or STAFF — any active shop user. */
    public User requireActiveUser(Long requestedByUserId) {
        User user = findAndCheckActive(requestedByUserId);
        if (user.getRole() == UserRole.SUPER_ADMIN) {
            throw new AccessDeniedException(
                "SUPER_ADMIN accounts cannot perform shop-level operations.");
        }
        return user;
    }

    /** Verifies both belong to the same shop. Prevents cross-shop data access. */
    public void requireSameShop(User requester, Long targetShopId) {
        if (requester.getShop() == null || !requester.getShop().getId().equals(targetShopId)) {
            throw new AccessDeniedException(
                "Access denied. You can only manage data within your own shop.");
        }
    }

    /** Prevents an admin from deactivating their own account. */
    public void requireNotSelf(Long requestedByUserId, Long targetUserId) {
        if (requestedByUserId.equals(targetUserId)) {
            throw new AccessDeniedException("You cannot deactivate your own account.");
        }
    }

    private User findAndCheckActive(Long userId) {
        if (userId == null) throw new IllegalArgumentException("userId cannot be null");
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Requesting user not found with id: " + userId));
        if (!user.isActive()) {
            throw new AccessDeniedException("Your account has been deactivated.");
        }
        return user;
    }
}
