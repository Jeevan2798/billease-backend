package com.shop.billing.repository;

import com.shop.billing.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByShopIdAndActiveTrue(Long shopId);
    List<Employee> findByShopId(Long shopId);
    /** Only checks active employees — exited employees can have their phone reused */
    boolean existsByPhoneAndShopIdAndActiveTrue(String phone, Long shopId);
}
