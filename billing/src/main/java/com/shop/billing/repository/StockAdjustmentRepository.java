package com.shop.billing.repository;

import com.shop.billing.entity.StockAdjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockAdjustmentRepository extends JpaRepository<StockAdjustment, Long> {
    List<StockAdjustment> findByShopIdOrderByCreatedAtDesc(Long shopId);
    List<StockAdjustment> findByProductIdOrderByCreatedAtDesc(Long productId);
}
