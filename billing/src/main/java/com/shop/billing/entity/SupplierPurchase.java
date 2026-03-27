package com.shop.billing.entity;

import com.shop.billing.enums.PaymentMode;
import com.shop.billing.enums.SupplierPurchaseStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "supplier_purchases")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SupplierPurchase {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Column(nullable = false)
    private String description; // what was bought

    /** Optional: list of items purchased */
    @OneToMany(mappedBy = "supplierPurchase", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<SupplierPurchaseItem> items = new ArrayList<>();

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal balanceAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SupplierPurchaseStatus status = SupplierPurchaseStatus.UNPAID;

    @Enumerated(EnumType.STRING)
    private PaymentMode paymentMode;

    private LocalDate purchaseDate;
    private String invoiceNumber; // supplier's invoice number
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp private LocalDateTime createdAt;
}
