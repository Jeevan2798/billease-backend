package com.shop.billing.dto.response;
import com.shop.billing.enums.PaymentMode; import com.shop.billing.enums.SupplierPurchaseStatus;
import lombok.*; import java.math.BigDecimal; import java.time.LocalDate; import java.time.LocalDateTime; import java.util.List;
@Data @Builder public class SupplierPurchaseResponse {
    private Long id; private Long supplierId; private String supplierName;
    private Long shopId; private String description;
    private List<SupplierPurchaseItemResponse> items;
    private BigDecimal totalAmount; private BigDecimal paidAmount; private BigDecimal balanceAmount;
    private SupplierPurchaseStatus status; private PaymentMode paymentMode;
    private LocalDate purchaseDate; private String invoiceNumber; private String notes;
    private String createdByName; private LocalDateTime createdAt;
}
