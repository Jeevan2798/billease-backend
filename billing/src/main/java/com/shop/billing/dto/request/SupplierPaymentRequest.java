package com.shop.billing.dto.request;
import com.shop.billing.enums.PaymentMode;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal; import lombok.Data;
@Data public class SupplierPaymentRequest {
    @NotNull private Long supplierId;
    @NotNull private Long shopId;
    private Long supplierPurchaseId;
    @NotNull private BigDecimal amount;
    @NotNull private PaymentMode paymentMode;
    private String notes;
    @NotNull private Long requestedByUserId;
}
