package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class StockPurchaseResponse {
    private Long id;
    private Long productId;
    private String productName;
    private String unit;
    private BigDecimal quantity;
    private BigDecimal purchasePricePerUnit;
    private String supplierName;
    private String notes;
    private LocalDateTime createdAt;
}
