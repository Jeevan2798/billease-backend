package com.shop.billing.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "expense_categories",
       uniqueConstraints = @UniqueConstraint(columnNames = {"name", "shop_id"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ExpenseCategory {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name; // e.g. "Employee Salary", "Transport", "Food & Tea", "Misc"

    private String description;
    private String color; // optional UI color hint e.g. "#FF6B6B"

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Builder.Default
    private boolean active = true;
}
