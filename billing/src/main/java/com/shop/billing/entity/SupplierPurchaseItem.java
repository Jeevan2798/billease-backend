package com.shop.billing.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "supplier_purchase_items")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SupplierPurchaseItem {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_purchase_id", nullable = false)
    private SupplierPurchase supplierPurchase;

    /** Optional link to a product in inventory */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private String itemName; // snapshot name in case product is deleted

    @Column(nullable = false, precision = 12, scale = 4)
    private BigDecimal quantity;

    private String unit;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;
}
