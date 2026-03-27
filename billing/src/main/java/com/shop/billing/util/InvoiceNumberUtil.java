package com.shop.billing.util;

import com.shop.billing.entity.InvoiceSequence;
import com.shop.billing.repository.InvoiceSequenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Thread-safe invoice number generator.
 *
 * Uses a dedicated invoice_sequences table with PESSIMISTIC_WRITE row lock.
 * The lock is held for the duration of the transaction, so concurrent
 * bill-creation requests are serialized at this point — impossible to get
 * duplicate invoice numbers even under high concurrency.
 *
 * Format: INV000001 … INV999999
 */
@Component
@RequiredArgsConstructor
public class InvoiceNumberUtil {

    private static final String PREFIX = "INV";

    private final InvoiceSequenceRepository invoiceSequenceRepository;

    /**
     * Must run inside an existing @Transactional context (BillService.createBill).
     * Propagation.MANDATORY ensures it is never called outside a transaction.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public String nextInvoiceNumber(Long shopId) {
        // Lock the row for this shop — blocks any concurrent transaction here
        InvoiceSequence seq = invoiceSequenceRepository
                .findByShopIdForUpdate(shopId)
                .orElseGet(() -> {
                    // First bill ever for this shop — create sequence row
                    InvoiceSequence newSeq = InvoiceSequence.builder()
                            .shopId(shopId)
                            .lastSequence(0)
                            .build();
                    return invoiceSequenceRepository.save(newSeq);
                });

        int next = seq.getLastSequence() + 1;
        seq.setLastSequence(next);
        invoiceSequenceRepository.save(seq);

        return PREFIX + String.format("%06d", next);
    }

    public String format(int sequence) {
        return PREFIX + String.format("%06d", sequence);
    }
}
