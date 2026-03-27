package com.shop.billing.dto.response;
import com.shop.billing.enums.PaymentMode; import lombok.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @Builder public class SupplierPaymentResponse {
    private Long id; private Long supplierId; private String supplierName;
    private Long supplierPurchaseId; private BigDecimal amount;
    private PaymentMode paymentMode; private String notes;
    private String createdByName; private LocalDateTime createdAt;
}
