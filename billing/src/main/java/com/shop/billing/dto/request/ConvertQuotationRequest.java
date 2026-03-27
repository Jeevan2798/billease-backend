package com.shop.billing.dto.request;
import com.shop.billing.enums.PaymentMode;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal; import lombok.Data;
@Data public class ConvertQuotationRequest {
    @NotNull private Long requestedByUserId;
    private BigDecimal paidAmount;
    private PaymentMode paymentMode;
    private Boolean isManualEntry;
    private String manualInvoiceNumber;
}
