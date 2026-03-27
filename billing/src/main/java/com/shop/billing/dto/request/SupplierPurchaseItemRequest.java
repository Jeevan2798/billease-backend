package com.shop.billing.dto.request;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal; import lombok.Data;
@Data public class SupplierPurchaseItemRequest {
    private Long productId;
    @NotBlank(message = "Item name required") private String itemName;
    @NotNull private BigDecimal quantity;
    private String unit;
    @NotNull private BigDecimal unitPrice;
}
