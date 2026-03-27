package com.shop.billing.repository;

import com.shop.billing.entity.ManualLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ManualLedgerEntryRepository extends JpaRepository<ManualLedgerEntry, Long> {
    List<ManualLedgerEntry> findByCustomerIdOrderByEntryDateAsc(Long customerId);
    List<ManualLedgerEntry> findByShopIdOrderByEntryDateDesc(Long shopId);
}
