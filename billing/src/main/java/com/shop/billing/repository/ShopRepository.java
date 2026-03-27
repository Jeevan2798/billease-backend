package com.shop.billing.repository;

import com.shop.billing.entity.Shop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShopRepository extends JpaRepository<Shop, Long> {

    List<Shop> findByActiveTrue();
    List<Shop> findByActiveFalse();
    boolean existsByName(String name);
    Optional<Shop> findByName(String name);

    /** For GST uniqueness — only check non-empty GST numbers */
    boolean existsByGstNumberAndGstNumberIsNotNull(String gstNumber);
    boolean existsByGstNumberAndIdNot(String gstNumber, Long id);
}
