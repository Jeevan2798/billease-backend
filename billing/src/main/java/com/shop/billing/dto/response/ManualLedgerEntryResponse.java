package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder
public class ManualLedgerEntryResponse {
    private Long id;
    private Long customerId;
    private String customerName;
    private LocalDate entryDate;
    private String entryType;
    private BigDecimal amount;
    private String description;
    private String reference;
    private Long shopId;
    private LocalDateTime createdAt;
}
