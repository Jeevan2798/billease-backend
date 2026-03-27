package com.shop.billing.repository;

import com.shop.billing.entity.SupplierPurchase;
import com.shop.billing.enums.SupplierPurchaseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;

public interface SupplierPurchaseRepository extends JpaRepository<SupplierPurchase, Long> {
    List<SupplierPurchase> findByShopIdOrderByCreatedAtDesc(Long shopId);
    List<SupplierPurchase> findBySupplierIdOrderByCreatedAtDesc(Long supplierId);
    List<SupplierPurchase> findBySupplierIdAndStatusOrderByCreatedAtDesc(Long supplierId, SupplierPurchaseStatus status);

    @Query("SELECT sp FROM SupplierPurchase sp WHERE sp.shop.id = :shopId " +
           "AND sp.purchaseDate BETWEEN :from AND :to ORDER BY sp.purchaseDate DESC")
    List<SupplierPurchase> findByShopIdAndDateRange(Long shopId, LocalDate from, LocalDate to);

    @Query("SELECT COALESCE(SUM(sp.totalAmount),0) FROM SupplierPurchase sp WHERE sp.shop.id = :shopId AND sp.purchaseDate BETWEEN :from AND :to")
    java.math.BigDecimal sumTotalByShopAndDateRange(Long shopId, LocalDate from, LocalDate to);

    @Query("SELECT COALESCE(SUM(sp.paidAmount),0) FROM SupplierPurchase sp WHERE sp.shop.id = :shopId AND sp.purchaseDate BETWEEN :from AND :to")
    java.math.BigDecimal sumPaidByShopAndDateRange(Long shopId, LocalDate from, LocalDate to);
}
