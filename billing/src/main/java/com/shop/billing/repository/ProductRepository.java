package com.shop.billing.repository;

import com.shop.billing.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByShopIdAndActiveTrue(Long shopId);

    List<Product> findByShopIdAndCategoryAndActiveTrue(Long shopId, String category);

    /**
     * PESSIMISTIC_WRITE: locks the product row during stock deduction.
     * Prevents two concurrent sales from both reading stock=10,
     * both deducting 8, and leaving stock at -6.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT p FROM Product p WHERE p.shop.id = :shopId AND p.active = true " +
           "AND p.stockQuantity <= p.lowStockThreshold")
    List<Product> findLowStockProducts(@Param("shopId") Long shopId);

    @Query("SELECT DISTINCT p.category FROM Product p " +
           "WHERE p.shop.id = :shopId AND p.active = true AND p.category IS NOT NULL")
    List<String> findDistinctCategoriesByShopId(@Param("shopId") Long shopId);
}
