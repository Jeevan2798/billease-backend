package com.shop.billing.repository;

import com.shop.billing.entity.SupplierPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SupplierPaymentRepository extends JpaRepository<SupplierPayment, Long> {
    List<SupplierPayment> findBySupplierIdOrderByCreatedAtDesc(Long supplierId);
    List<SupplierPayment> findBySupplierPurchaseIdOrderByCreatedAtDesc(Long purchaseId);
    List<SupplierPayment> findByShopIdOrderByCreatedAtDesc(Long shopId);
}
