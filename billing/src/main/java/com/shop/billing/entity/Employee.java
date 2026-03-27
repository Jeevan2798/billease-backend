package com.shop.billing.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Employee — shop staff tracked for attendance.
 * SEPARATE from User (login accounts). An employee is a physical person
 * working at the shop. They may or may not have a login account.
 *
 * Examples:
 *   - Delivery boy      → Employee, no login User
 *   - Shop manager      → Employee + login User (ADMIN role)
 *   - Cashier           → Employee + login User (STAFF role)
 */
@Entity
@Table(name = "employees",
       indexes = {
           @Index(name = "idx_employee_shop_id", columnList = "shop_id"),
           @Index(name = "idx_employee_active",  columnList = "active")
       })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String phone;

    private String role;          // e.g. "Cashier", "Delivery", "Store Manager"

    /** Monthly salary for reference — not used in payroll calculations */
    private java.math.BigDecimal monthlySalary;

    /** Date they joined the shop */
    private LocalDate joinDate;

    /** Date they left — null if still active */
    private LocalDate exitDate;

    private String exitReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Builder.Default
    private boolean active = true;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
