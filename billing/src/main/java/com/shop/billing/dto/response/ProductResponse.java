package com.shop.billing.dto.response;

import com.shop.billing.enums.MeasurementUnit;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ProductResponse {
    private Long id;
    private String name;
    private String category;
    private BigDecimal price;
    private BigDecimal stockQuantity;
    private MeasurementUnit unit;
    private BigDecimal lowStockThreshold;
    private boolean lowStock;
    private Long shopId;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
