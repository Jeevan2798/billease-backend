package com.shop.billing.service;

import com.shop.billing.dto.response.*;
import com.shop.billing.entity.*;
import com.shop.billing.repository.*;
import com.shop.billing.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LedgerService {

    private final CustomerRepository         customerRepository;
    private final BillRepository             billRepository;
    private final PaymentRepository          paymentRepository;
    private final SupplierRepository         supplierRepository;
    private final SupplierPurchaseRepository supplierPurchaseRepository;
    private final SupplierPaymentRepository  supplierPaymentRepository;
    private final ExpenseRepository          expenseRepository;
    private final ShopService                shopService;
    private final ManualLedgerEntryRepository manualLedgerRepo;

    // ── Customer Ledger ───────────────────────────────────────────────────────
    public LedgerResponse getCustomerLedger(Long customerId, LocalDate from, LocalDate to) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        List<LedgerEntryResponse> entries = new ArrayList<>();

        // Bills — they are debits (customer owes us)
        billRepository.findByCustomerIdAndShopId(customerId, customer.getShop().getId())
                .forEach(bill -> {
                    if (bill.getCreatedAt().toLocalDate().compareTo(from) >= 0
                            && bill.getCreatedAt().toLocalDate().compareTo(to) <= 0) {
                        entries.add(LedgerEntryResponse.builder()
                                .date(bill.getCreatedAt())
                                .type("BILL").reference(bill.getInvoiceNumber())
                                .description("Invoice for " + bill.getItems().size() + " item(s)")
                                .debit(bill.getTotalAmount()).credit(BigDecimal.ZERO)
                                .balance(BigDecimal.ZERO).build());
                        // If partially paid at billing, add the credit too
                        if (bill.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
                            entries.add(LedgerEntryResponse.builder()
                                    .date(bill.getCreatedAt())
                                    .type("PAYMENT").reference(bill.getInvoiceNumber())
                                    .description("Payment at billing")
                                    .debit(BigDecimal.ZERO).credit(bill.getPaidAmount())
                                    .balance(BigDecimal.ZERO).build());
                        }
                    }
                });

        // Standalone payments
        paymentRepository.findByCustomerId(customerId).forEach(p -> {
            if (p.getCreatedAt().toLocalDate().compareTo(from) >= 0
                    && p.getCreatedAt().toLocalDate().compareTo(to) <= 0
                    && p.getBill() == null) {  // standalone only, billing payments already counted above
                entries.add(LedgerEntryResponse.builder()
                        .date(p.getCreatedAt()).type("PAYMENT").reference("")
                        .description("Payment received")
                        .debit(BigDecimal.ZERO).credit(p.getAmount())
                        .balance(BigDecimal.ZERO).build());
            }
        });

        // Sort by date
        // Manual entries (past offline ledger imports)
        manualLedgerRepo.findByCustomerIdOrderByEntryDateAsc(customerId).forEach(m -> {
            if ((m.getEntryDate().isEqual(from) || m.getEntryDate().isAfter(from))
                    && (m.getEntryDate().isEqual(to) || m.getEntryDate().isBefore(to))) {
                entries.add(LedgerEntryResponse.builder()
                        .date(m.getEntryDate().atStartOfDay())
                        .type("MANUAL_" + m.getEntryType())
                        .reference(m.getReference() != null ? m.getReference() : "Manual")
                        .description(m.getDescription())
                        .debit("DEBIT".equals(m.getEntryType()) ? m.getAmount() : java.math.BigDecimal.ZERO)
                        .credit("CREDIT".equals(m.getEntryType()) ? m.getAmount() : java.math.BigDecimal.ZERO)
                        .balance(java.math.BigDecimal.ZERO).build());
            }
        });

        entries.sort(Comparator.comparing(LedgerEntryResponse::getDate));

        // Compute running balance
        BigDecimal balance = BigDecimal.ZERO;
        for (LedgerEntryResponse e : entries) {
            balance = balance.add(e.getDebit()).subtract(e.getCredit());
            e.setBalance(balance);
        }

        BigDecimal totalDebit  = entries.stream().map(LedgerEntryResponse::getDebit) .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCredit = entries.stream().map(LedgerEntryResponse::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);

        return LedgerResponse.builder()
                .entityName(customer.getName()).fromDate(from).toDate(to)
                .openingBalance(BigDecimal.ZERO)
                .totalDebit(totalDebit).totalCredit(totalCredit)
                .closingBalance(totalDebit.subtract(totalCredit))
                .entries(entries).build();
    }

    // ── Supplier Ledger ───────────────────────────────────────────────────────
    public LedgerResponse getSupplierLedger(Long supplierId, LocalDate from, LocalDate to) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        List<LedgerEntryResponse> entries = new ArrayList<>();

        supplierPurchaseRepository.findBySupplierIdOrderByCreatedAtDesc(supplierId).forEach(p -> {
            if (p.getPurchaseDate().compareTo(from) >= 0 && p.getPurchaseDate().compareTo(to) <= 0) {
                entries.add(LedgerEntryResponse.builder()
                        .date(p.getCreatedAt()).type("PURCHASE")
                        .reference(p.getInvoiceNumber() != null ? p.getInvoiceNumber() : "")
                        .description(p.getDescription())
                        .debit(p.getTotalAmount()).credit(BigDecimal.ZERO)
                        .balance(BigDecimal.ZERO).build());
                if (p.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
                    entries.add(LedgerEntryResponse.builder()
                            .date(p.getCreatedAt()).type("PAYMENT").reference("")
                            .description("Payment at purchase")
                            .debit(BigDecimal.ZERO).credit(p.getPaidAmount())
                            .balance(BigDecimal.ZERO).build());
                }
            }
        });

        supplierPaymentRepository.findBySupplierIdOrderByCreatedAtDesc(supplierId).forEach(p -> {
            if (p.getCreatedAt().toLocalDate().compareTo(from) >= 0
                    && p.getCreatedAt().toLocalDate().compareTo(to) <= 0
                    && p.getSupplierPurchase() == null) {
                entries.add(LedgerEntryResponse.builder()
                        .date(p.getCreatedAt()).type("SUPPLIER_PAYMENT").reference("")
                        .description("Payment to supplier")
                        .debit(BigDecimal.ZERO).credit(p.getAmount())
                        .balance(BigDecimal.ZERO).build());
            }
        });

        entries.sort(Comparator.comparing(LedgerEntryResponse::getDate));
        BigDecimal balance = BigDecimal.ZERO;
        for (LedgerEntryResponse e : entries) {
            balance = balance.add(e.getDebit()).subtract(e.getCredit());
            e.setBalance(balance);
        }

        BigDecimal totalDebit  = entries.stream().map(LedgerEntryResponse::getDebit) .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCredit = entries.stream().map(LedgerEntryResponse::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);

        return LedgerResponse.builder()
                .entityName(supplier.getName()).fromDate(from).toDate(to)
                .openingBalance(BigDecimal.ZERO)
                .totalDebit(totalDebit).totalCredit(totalCredit)
                .closingBalance(totalDebit.subtract(totalCredit))
                .entries(entries).build();
    }

    // ── Shop Ledger (P&L) ─────────────────────────────────────────────────────
    public LedgerResponse getShopLedger(Long shopId, LocalDate from, LocalDate to) {
        shopService.findById(shopId);
        List<LedgerEntryResponse> entries = new ArrayList<>();

        // Shop Ledger = ONLY internal shop expenses (salary, transport, food, utilities, misc).
        // Customer bills/payments belong in Customer Ledger.
        // Supplier purchases belong in Supplier Ledger.
        // Use Combined Ledger for the full P&L view.
        expenseRepository.findByShopIdAndTypeAndDateRange(
                shopId, com.shop.billing.enums.ExpenseType.SHOP, from, to).forEach(e -> {
            entries.add(LedgerEntryResponse.builder()
                    .date(e.getCreatedAt()).type("EXPENSE")
                    .reference(e.getCategory().getName())
                    .description(e.getDescription())
                    .debit(e.getAmount()).credit(BigDecimal.ZERO)
                    .balance(BigDecimal.ZERO).build());
        });

        entries.sort(Comparator.comparing(LedgerEntryResponse::getDate));
        BigDecimal balance = BigDecimal.ZERO;
        for (LedgerEntryResponse e : entries) {
            balance = balance.add(e.getCredit()).subtract(e.getDebit());
            e.setBalance(balance);
        }

        BigDecimal totalCredit = entries.stream().map(LedgerEntryResponse::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDebit  = entries.stream().map(LedgerEntryResponse::getDebit) .reduce(BigDecimal.ZERO, BigDecimal::add);

        return LedgerResponse.builder()
                .entityName("Shop Profit & Loss").fromDate(from).toDate(to)
                .openingBalance(BigDecimal.ZERO)
                .totalDebit(totalDebit).totalCredit(totalCredit)
                .closingBalance(totalCredit.subtract(totalDebit))
                .entries(entries).build();
    }

    // ── Combined Ledger (all types in one) ────────────────────────────────────
    public LedgerResponse getCombinedLedger(Long shopId, LocalDate from, LocalDate to) {
        shopService.findById(shopId);
        List<LedgerEntryResponse> entries = new ArrayList<>();

        // All customer bills (income)
        billRepository.findByShopIdAndDateRange(shopId,
                from.atStartOfDay(), to.plusDays(1).atStartOfDay()).forEach(bill -> {
            if (bill.getStatus().name().equals("CANCELLED")) return;
            entries.add(LedgerEntryResponse.builder()
                    .date(bill.getCreatedAt()).type("BILL")
                    .reference(bill.getInvoiceNumber())
                    .description("Sale" + (bill.getCustomer() != null ? " to " + bill.getCustomer().getName() : " (Walk-in)"))
                    .debit(BigDecimal.ZERO).credit(bill.getTotalAmount())
                    .balance(BigDecimal.ZERO).build());
        });

        // All supplier purchases (outgoing)
        supplierPurchaseRepository.findByShopIdAndDateRange(shopId, from, to).forEach(p -> {
            entries.add(LedgerEntryResponse.builder()
                    .date(p.getCreatedAt()).type("PURCHASE")
                    .reference(p.getSupplier().getName())
                    .description(p.getDescription())
                    .debit(p.getTotalAmount()).credit(BigDecimal.ZERO)
                    .balance(BigDecimal.ZERO).build());
        });

        // All shop expenses (outgoing)
        expenseRepository.findByShopIdAndDateRange(shopId, from, to).forEach(e -> {
            entries.add(LedgerEntryResponse.builder()
                    .date(e.getCreatedAt()).type("EXPENSE")
                    .reference(e.getCategory().getName())
                    .description(e.getDescription())
                    .debit(e.getAmount()).credit(BigDecimal.ZERO)
                    .balance(BigDecimal.ZERO).build());
        });

        // Standalone customer payments NOT linked to a bill (advance payments, goodwill credits etc.)
        // Bill-linked payments are NOT added here — they are already represented by the bill entry above.
        // Adding both would double-count: bill shows revenue earned, payment shows the same cash received twice.
        paymentRepository.findByShopIdOrderByCreatedAtDesc(shopId).forEach(p -> {
            // Only include payments that have no associated bill
            if (p.getBill() == null) {
                entries.add(LedgerEntryResponse.builder()
                        .date(p.getCreatedAt()).type("PAYMENT")
                        .reference("")
                        .description("Advance/standalone payment from " + p.getCustomer().getName())
                        .debit(BigDecimal.ZERO).credit(p.getAmount())
                        .balance(BigDecimal.ZERO).build());
            }
        });

        // All supplier payments (outgoing)
        supplierPaymentRepository.findByShopIdOrderByCreatedAtDesc(shopId).forEach(p -> {
            if (p.getCreatedAt().toLocalDate().compareTo(from) >= 0
                    && p.getCreatedAt().toLocalDate().compareTo(to) <= 0) {
                entries.add(LedgerEntryResponse.builder()
                        .date(p.getCreatedAt()).type("SUPPLIER_PAYMENT")
                        .reference(p.getSupplier().getName())
                        .description("Payment to supplier")
                        .debit(p.getAmount()).credit(BigDecimal.ZERO)
                        .balance(BigDecimal.ZERO).build());
            }
        });

        // Manual ledger entries (past offline notebook records for all customers in this shop)
        // These represent historical debit/credit adjustments that affect the shop's true P&L.
        manualLedgerRepo.findByShopIdOrderByEntryDateDesc(shopId).forEach(m -> {
            if ((m.getEntryDate().isEqual(from) || m.getEntryDate().isAfter(from))
                    && (m.getEntryDate().isEqual(to) || m.getEntryDate().isBefore(to))) {
                // ── Perspective inversion for Shop P&L ──────────────────────────────
                // In CUSTOMER ledger:  DEBIT = customer owes us,  CREDIT = customer paid
                // In SHOP P&L:         DEBIT = customer owed us → this is INCOME (credit side)
                //                      CREDIT = we gave refund   → this is EXPENSE (debit side)
                //
                // Example: "ADITYA bought ₹4,000 on credit in the old notebook"
                //   → Manual entry type = DEBIT (customer owes ₹4,000)
                //   → In Combined Ledger = CREDIT ₹4,000 (shop earned ₹4,000)
                entries.add(LedgerEntryResponse.builder()
                        .date(m.getEntryDate().atStartOfDay())
                        .type("MANUAL_" + m.getEntryType())
                        .reference(m.getReference() != null ? m.getReference() : "Manual")
                        .description("Manual: " + m.getDescription() + " (" + m.getCustomer().getName() + ")")
                        // INVERT: customer DEBIT → shop CREDIT (income earned)
                        //         customer CREDIT → shop DEBIT (refund given)
                        .credit("DEBIT".equals(m.getEntryType()) ? m.getAmount() : BigDecimal.ZERO)
                        .debit("CREDIT".equals(m.getEntryType()) ? m.getAmount() : BigDecimal.ZERO)
                        .balance(BigDecimal.ZERO).build());
            }
        });

        entries.sort(Comparator.comparing(LedgerEntryResponse::getDate));
        BigDecimal balance = BigDecimal.ZERO;
        for (LedgerEntryResponse e : entries) {
            balance = balance.add(e.getCredit()).subtract(e.getDebit());
            e.setBalance(balance);
        }

        BigDecimal totalCredit = entries.stream().map(LedgerEntryResponse::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDebit  = entries.stream().map(LedgerEntryResponse::getDebit).reduce(BigDecimal.ZERO, BigDecimal::add);

        return LedgerResponse.builder()
                .entityName("Combined Shop Ledger").fromDate(from).toDate(to)
                .openingBalance(BigDecimal.ZERO)
                .totalDebit(totalDebit).totalCredit(totalCredit)
                .closingBalance(totalCredit.subtract(totalDebit))
                .entries(entries).build();
    }
}
