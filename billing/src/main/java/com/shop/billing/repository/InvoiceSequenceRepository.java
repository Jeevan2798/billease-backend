package com.shop.billing.repository;

import com.shop.billing.entity.InvoiceSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InvoiceSequenceRepository extends JpaRepository<InvoiceSequence, Long> {

    /**
     * PESSIMISTIC_WRITE lock: only one transaction can read+increment at a time.
     * Any concurrent request blocks here until the first commits — no duplicate numbers.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM InvoiceSequence s WHERE s.shopId = :shopId")
    Optional<InvoiceSequence> findByShopIdForUpdate(@Param("shopId") Long shopId);

    Optional<InvoiceSequence> findByShopId(Long shopId);
}
