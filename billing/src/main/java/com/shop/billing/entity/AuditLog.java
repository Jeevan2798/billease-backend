package com.shop.billing.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Audit trail for sensitive operations.
 * Tracks: bill cancellations, user creation/deactivation,
 *         password resets, shop status changes, stock adjustments.
 */
@Entity
@Table(name = "audit_logs",
       indexes = {
           @Index(name = "idx_audit_user_id",    columnList = "user_id"),
           @Index(name = "idx_audit_shop_id",    columnList = "shop_id"),
           @Index(name = "idx_audit_created_at", columnList = "created_at"),
           @Index(name = "idx_audit_action",     columnList = "action")
       })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The user who performed the action */
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", length = 100)
    private String username;

    /** Shop context (null for SUPER_ADMIN actions) */
    @Column(name = "shop_id")
    private Long shopId;

    /** Action code: BILL_CANCEL, USER_CREATE, USER_DEACTIVATE,
     *  PASSWORD_RESET, SHOP_STATUS_CHANGE, STOCK_ADJUST, LOGIN_FAIL, LOGIN_SUCCESS, LOGOUT */
    @Column(nullable = false, length = 50)
    private String action;

    /** Human-readable description */
    @Column(length = 1000)
    private String description;

    /** The resource type being acted on: BILL, USER, SHOP, PRODUCT, etc. */
    @Column(name = "resource_type", length = 50)
    private String resourceType;

    /** The ID of the resource being acted on */
    @Column(name = "resource_id")
    private Long resourceId;

    /** IP address of the request */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
