package com.shop.billing.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Per-shop invoice sequence table.
 * Using a dedicated row per shop with PESSIMISTIC_WRITE lock
 * eliminates the race condition that exists when doing MAX(invoiceNumber).
 * Only one transaction can hold the lock at a time — guaranteed sequential numbers.
 */
@Entity
@Table(name = "invoice_sequences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceSequence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shop_id", nullable = false, unique = true)
    private Long shopId;

    @Column(name = "last_sequence", nullable = false)
    @Builder.Default
    private int lastSequence = 0;
}
