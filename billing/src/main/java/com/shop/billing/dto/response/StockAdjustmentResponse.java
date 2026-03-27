package com.shop.billing.dto.response;
import com.shop.billing.enums.StockAdjustmentType; import lombok.*;
import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @Builder public class StockAdjustmentResponse {
    private Long id; private Long productId; private String productName;
    private Long shopId; private BigDecimal quantity;
    private StockAdjustmentType adjustmentType; private String reason;
    private BigDecimal stockBefore; private BigDecimal stockAfter;
    private String createdByName; private LocalDateTime createdAt;
}
