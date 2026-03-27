package com.shop.billing.dto.request;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal; import lombok.Data;
@Data public class QuotationItemRequest {
    private Long productId;
    @NotBlank private String productName;
    @NotNull private BigDecimal quantity;
    private String unit;
    @NotNull private BigDecimal unitPrice;
}
