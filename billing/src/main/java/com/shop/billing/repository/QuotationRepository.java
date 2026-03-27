package com.shop.billing.repository;

import com.shop.billing.entity.Quotation;
import com.shop.billing.enums.QuotationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface QuotationRepository extends JpaRepository<Quotation, Long> {
    List<Quotation> findByShopIdOrderByCreatedAtDesc(Long shopId);
    List<Quotation> findByShopIdAndStatusOrderByCreatedAtDesc(Long shopId, QuotationStatus status);
    List<Quotation> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Quotation> findByQuotationNumber(String quotationNumber);

    @Query("SELECT COALESCE(MAX(CAST(SUBSTRING(q.quotationNumber, 3) AS int)),0) FROM Quotation q WHERE q.shop.id = :shopId")
    Integer findMaxSequenceByShopId(Long shopId);
}
