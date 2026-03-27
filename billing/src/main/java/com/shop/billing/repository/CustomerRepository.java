package com.shop.billing.repository;

import com.shop.billing.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findByShopIdAndActiveTrue(Long shopId);

    @Query("SELECT c FROM Customer c WHERE c.shop.id = :shopId AND c.active = true AND c.outstandingCredit > 0")
    List<Customer> findCustomersWithPendingDues(@Param("shopId") Long shopId);

    boolean existsByPhoneAndShopId(String phone, Long shopId);
}
