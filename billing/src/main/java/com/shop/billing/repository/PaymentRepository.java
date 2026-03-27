package com.shop.billing.repository;

import com.shop.billing.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Payment> findByBillIdOrderByCreatedAtDesc(Long billId);
    List<Payment> findByShopIdOrderByCreatedAtDesc(Long shopId);

    @org.springframework.data.jpa.repository.Query("SELECT p FROM Payment p WHERE p.customer.id = :customerId AND p.bill IS NULL ORDER BY p.createdAt DESC")
    List<Payment> findByCustomerId(@org.springframework.data.repository.query.Param("customerId") Long customerId);

}
