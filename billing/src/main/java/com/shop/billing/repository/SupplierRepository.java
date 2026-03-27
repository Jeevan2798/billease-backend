package com.shop.billing.repository;

import com.shop.billing.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findByShopIdAndActiveTrue(Long shopId);
    boolean existsByPhoneAndShopId(String phone, Long shopId);

    @Query("SELECT s FROM Supplier s WHERE s.shop.id = :shopId AND s.outstandingBalance > 0 AND s.active = true")
    List<Supplier> findSuppliersWithPendingBalance(Long shopId);
}
