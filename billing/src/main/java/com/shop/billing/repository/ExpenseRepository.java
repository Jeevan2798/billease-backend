package com.shop.billing.repository;

import com.shop.billing.entity.Expense;
import com.shop.billing.enums.ExpenseType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByShopIdOrderByExpenseDateDescCreatedAtDesc(Long shopId);

    @Query("SELECT e FROM Expense e WHERE e.shop.id = :shopId " +
           "AND e.expenseDate BETWEEN :from AND :to ORDER BY e.expenseDate DESC")
    List<Expense> findByShopIdAndDateRange(Long shopId, LocalDate from, LocalDate to);

    @Query("SELECT e FROM Expense e WHERE e.shop.id = :shopId AND e.expenseType = :type " +
           "AND e.expenseDate BETWEEN :from AND :to ORDER BY e.expenseDate DESC")
    List<Expense> findByShopIdAndTypeAndDateRange(Long shopId, ExpenseType type, LocalDate from, LocalDate to);

    @Query("SELECT COALESCE(SUM(e.amount),0) FROM Expense e WHERE e.shop.id = :shopId AND e.expenseDate BETWEEN :from AND :to")
    java.math.BigDecimal sumByShopAndDateRange(Long shopId, LocalDate from, LocalDate to);

    @Query("SELECT COALESCE(SUM(e.amount),0) FROM Expense e WHERE e.shop.id = :shopId " +
           "AND e.category.id = :categoryId AND e.expenseDate BETWEEN :from AND :to")
    java.math.BigDecimal sumByCategoryAndDateRange(Long shopId, Long categoryId, LocalDate from, LocalDate to);
}
