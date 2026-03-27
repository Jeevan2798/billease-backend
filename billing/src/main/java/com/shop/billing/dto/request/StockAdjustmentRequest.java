package com.shop.billing.dto.request;
import com.shop.billing.enums.StockAdjustmentType;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal; import lombok.Data;
@Data public class StockAdjustmentRequest {
    @NotNull private Long productId;
    @NotNull private Long shopId;
    @NotNull private BigDecimal quantity;
    @NotNull private StockAdjustmentType adjustmentType;
    @NotBlank(message = "Reason is required") private String reason;
    @NotNull private Long requestedByUserId;
}
