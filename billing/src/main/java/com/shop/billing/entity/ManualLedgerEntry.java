package com.shop.billing.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Manual ledger entry — for importing past offline ledger records.
 *
 * Use cases:
 *   1. Customer had ₹5000 outstanding in the paper notebook before switching
 *      to BillEase → add a manual DEBIT entry dated that day
 *   2. Old purchase paid in cash not yet in system → add manual DEBIT to customer
 *   3. Old credit note → add manual CREDIT
 *
 * These entries appear in the customer ledger exactly like bills and payments,
 * so the opening balance becomes correct from day one.
 */
@Entity
@Table(name = "manual_ledger_entries",
       indexes = {
           @Index(name = "idx_manual_ledger_customer",  columnList = "customer_id"),
           @Index(name = "idx_manual_ledger_shop",      columnList = "shop_id"),
           @Index(name = "idx_manual_ledger_date",      columnList = "entry_date")
       })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ManualLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    /** The actual date of the original transaction (can be in the past) */
    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    /** DEBIT = customer owes money (sale/opening balance), CREDIT = payment received */
    @Column(nullable = false)
    private String entryType;   // "DEBIT" | "CREDIT"

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String description; // e.g. "Opening balance from old ledger", "Cash purchase 15-Jan"

    private String reference;   // optional — old bill number, receipt number etc.

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
