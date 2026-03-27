package com.shop.billing.repository;

import com.shop.billing.entity.StockPurchase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockPurchaseRepository extends JpaRepository<StockPurchase, Long> {
    List<StockPurchase> findByShopIdOrderByCreatedAtDesc(Long shopId);
    List<StockPurchase> findByProductIdOrderByCreatedAtDesc(Long productId);
}
