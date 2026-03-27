package com.shop.billing.repository;

import com.shop.billing.entity.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, Long> {
    List<ExpenseCategory> findByShopIdAndActiveTrue(Long shopId);
    boolean existsByNameAndShopId(String name, Long shopId);
}
