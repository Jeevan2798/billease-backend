package com.shop.billing.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Daily attendance record for an employee.
 * One record per employee per day.
 */
@Entity
@Table(name = "attendance",
       uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "attendance_date"}),
       indexes = {
           @Index(name = "idx_attendance_employee",  columnList = "employee_id"),
           @Index(name = "idx_attendance_shop_date", columnList = "shop_id, attendance_date"),
           @Index(name = "idx_attendance_date",      columnList = "attendance_date")
       })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    /**
     * PRESENT / ABSENT / HALF_DAY / PAID_LEAVE / UNPAID_LEAVE / HOLIDAY
     */
    @Column(nullable = false)
    @Builder.Default
    private String status = "PRESENT";

    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marked_by")
    private User markedBy;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
