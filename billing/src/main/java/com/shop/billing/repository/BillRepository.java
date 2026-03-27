package com.shop.billing.repository;

import com.shop.billing.entity.Bill;
import com.shop.billing.enums.BillStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {

    Optional<Bill> findByInvoiceNumber(String invoiceNumber);

    List<Bill> findByShopIdOrderByCreatedAtDesc(Long shopId);

    List<Bill> findByShopIdAndCustomerIdOrderByCreatedAtDesc(Long shopId, Long customerId);

    List<Bill> findByShopIdAndStatusOrderByCreatedAtDesc(Long shopId, BillStatus status);

    @Query("SELECT b FROM Bill b WHERE b.shop.id = :shopId AND b.createdAt BETWEEN :from AND :to ORDER BY b.createdAt DESC")
    List<Bill> findByShopIdAndDateRange(@Param("shopId") Long shopId,
                                        @Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(MAX(CAST(SUBSTRING(b.invoiceNumber, 4) AS int)), 0) FROM Bill b WHERE b.shop.id = :shopId AND b.invoiceNumber LIKE CONCAT('INV', '%')")
    Integer findMaxInvoiceSequenceByShopId(@Param("shopId") Long shopId);

    @Query("SELECT COUNT(b) FROM Bill b WHERE b.shop.id = :shopId AND b.status != 'CANCELLED' AND b.createdAt BETWEEN :from AND :to")
    long countActiveBillsByShopIdAndDateRange(@Param("shopId") Long shopId,
                                              @Param("from") LocalDateTime from,
                                              @Param("to") LocalDateTime to);

    @Query("SELECT COUNT(b) FROM Bill b WHERE b.shop.id = :shopId AND b.status = 'CANCELLED' AND b.createdAt BETWEEN :from AND :to")
    long countCancelledBillsByShopIdAndDateRange(@Param("shopId") Long shopId,
                                                 @Param("from") LocalDateTime from,
                                                 @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(b.totalAmount), 0) FROM Bill b WHERE b.shop.id = :shopId AND b.status != 'CANCELLED' AND b.createdAt BETWEEN :from AND :to")
    java.math.BigDecimal sumRevenueByShopIdAndDateRange(@Param("shopId") Long shopId,
                                                        @Param("from") LocalDateTime from,
                                                        @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(b.discountAmount), 0) FROM Bill b WHERE b.shop.id = :shopId AND b.status != 'CANCELLED' AND b.createdAt BETWEEN :from AND :to")
    java.math.BigDecimal sumDiscountByShopIdAndDateRange(@Param("shopId") Long shopId,
                                                         @Param("from") LocalDateTime from,
                                                         @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(b.paidAmount), 0) FROM Bill b WHERE b.shop.id = :shopId AND b.status != 'CANCELLED' AND b.createdAt BETWEEN :from AND :to")
    java.math.BigDecimal sumPaidByShopIdAndDateRange(@Param("shopId") Long shopId,
                                                     @Param("from") LocalDateTime from,
                                                     @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(b.balanceAmount), 0) FROM Bill b WHERE b.shop.id = :shopId AND b.status != 'CANCELLED' AND b.createdAt BETWEEN :from AND :to")
    java.math.BigDecimal sumOutstandingByShopIdAndDateRange(@Param("shopId") Long shopId,
                                                            @Param("from") LocalDateTime from,
                                                            @Param("to") LocalDateTime to);

    @Query("SELECT b FROM Bill b WHERE b.customer.id = :customerId AND b.shop.id = :shopId ORDER BY b.createdAt DESC")
    List<Bill> findByCustomerIdAndShopId(@Param("customerId") Long customerId,
                                         @Param("shopId") Long shopId);
}
