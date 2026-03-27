package com.shop.billing.entity;

import com.shop.billing.enums.StockAdjustmentType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_adjustments")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class StockAdjustment {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    /** Positive = ADD stock, Negative = DEDUCT stock.
     *  Stored as absolute value; direction comes from adjustmentType. */
    @Column(nullable = false, precision = 12, scale = 4)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockAdjustmentType adjustmentType;

    @Column(nullable = false)
    private String reason; // e.g. "Damaged in storage", "Stock count correction"

    /** Stock quantity BEFORE this adjustment (for audit trail) */
    @Column(nullable = false, precision = 12, scale = 4)
    private BigDecimal stockBefore;

    /** Stock quantity AFTER this adjustment */
    @Column(nullable = false, precision = 12, scale = 4)
    private BigDecimal stockAfter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp private LocalDateTime createdAt;
}
