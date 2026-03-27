package com.shop.billing.service;

import com.shop.billing.entity.AuditLog;
import com.shop.billing.entity.User;
import com.shop.billing.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Audit log service — records sensitive operations asynchronously
 * so they never slow down the main request path.
 *
 * AUTH events:   LOGIN_SUCCESS, LOGIN_FAIL, LOGOUT, PASSWORD_CHANGE
 * ADMIN events:  SHOP_CREATE, SHOP_STATUS_CHANGE, USER_CREATE, PASSWORD_RESET
 * SHOP events:   BILL_CREATE, BILL_CANCEL, PAYMENT_RECORD,
 *                CUSTOMER_CREATE, PRODUCT_CREATE, PRODUCT_UPDATE,
 *                STOCK_ADJUST, SUPPLIER_CREATE, EXPENSE_RECORD,
 *                EMPLOYEE_ADD, EMPLOYEE_EXIT, EMPLOYEE_UPDATE,
 *                QUOTATION_CREATE, QUOTATION_CONVERT
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void log(String action, String description, Long userId, String username,
                    Long shopId, String resourceType, Long resourceId, String ipAddress) {
        try {
            AuditLog entry = AuditLog.builder()
                    .action(action)
                    .description(description)
                    .userId(userId)
                    .username(username)
                    .shopId(shopId)
                    .resourceType(resourceType)
                    .resourceId(resourceId)
                    .ipAddress(ipAddress)
                    .createdAt(LocalDateTime.now())
                    .build();
            auditLogRepository.save(entry);
        } catch (Exception e) {
            // Never let audit logging break the main flow
            log.error("Failed to write audit log: action={} user={} error={}", action, username, e.getMessage());
        }
    }

    /** Convenience — log from a User entity */
    @Async
    public void logFromUser(String action, String description, User user,
                            String resourceType, Long resourceId, String ipAddress) {
        log(action, description,
                user.getId(), user.getUsername(),
                user.getShop() != null ? user.getShop().getId() : null,
                resourceType, resourceId, ipAddress);
    }

    /** Convenience — login/logout events where we may not have a full User yet */
    @Async
    public void logAuth(String action, String description, Long userId,
                        String username, String ipAddress) {
        log(action, description, userId, username, null, "AUTH", null, ipAddress);
    }
}
