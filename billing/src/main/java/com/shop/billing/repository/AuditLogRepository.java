package com.shop.billing.repository;

import com.shop.billing.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByShopIdOrderByCreatedAtDesc(Long shopId);

    List<AuditLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<AuditLog> findByActionOrderByCreatedAtDesc(String action);

    Page<AuditLog> findByShopIdAndCreatedAtBetween(Long shopId, LocalDateTime from, LocalDateTime to, Pageable pageable);

    org.springframework.data.domain.Page<com.shop.billing.entity.AuditLog>
        findAllByOrderByCreatedAtDesc(org.springframework.data.domain.Pageable pageable);

    org.springframework.data.domain.Page<com.shop.billing.entity.AuditLog>
        findByShopIdOrderByCreatedAtDesc(Long shopId, org.springframework.data.domain.Pageable pageable);
}
