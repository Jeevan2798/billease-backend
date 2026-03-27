package com.shop.billing.dto.request;
import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.NotEmpty;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import lombok.Data;
@Data public class QuotationRequest {
    @NotNull private Long shopId;
    private Long customerId;
    private String customerName; private String customerPhone;
    @NotEmpty(message = "At least one item is required") private List<QuotationItemRequest> items;
    private BigDecimal discountPercent;
    private LocalDate validUntil;
    private String notes; private String termsAndConditions;
    @NotNull private Long requestedByUserId;

}
