package com.shop.billing.entity;

import com.shop.billing.enums.UserRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = true)  // null for SUPER_ADMIN
    private Shop shop;

    @Builder.Default
    private boolean active = true;

    // ── Security fields ───────────────────────────────────────────────────────

    /** Number of consecutive failed login attempts since last success */
    @Builder.Default
    @Column(nullable = false)
    private int failedLoginAttempts = 0;

    /** When null = not locked. When set = locked until this timestamp. */
    private LocalDateTime lockedUntil;

    /** Timestamp of the last successful login */
    private LocalDateTime lastLoginAt;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
