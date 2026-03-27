package com.shop.billing.dto.response;
import com.shop.billing.enums.QuotationStatus; import lombok.*;
import java.math.BigDecimal; import java.time.LocalDate; import java.time.LocalDateTime; import java.util.List;
@Data @Builder public class QuotationResponse {
    private Long id; private String quotationNumber; private Long shopId;
    private Long customerId; private String customerName; private String customerPhone;
    private List<QuotationItemResponse> items;
    private BigDecimal subtotal; private BigDecimal discountPercent;
    private BigDecimal discountAmount; private BigDecimal totalAmount;
    private QuotationStatus status; private LocalDate validUntil;
    private String notes; private String termsAndConditions;
    private Long convertedBillId; private String convertedInvoiceNumber;
    private String createdByName; private LocalDateTime createdAt; private LocalDateTime updatedAt;
}
