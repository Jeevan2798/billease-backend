package com.shop.billing.dto.request;
import com.shop.billing.enums.PaymentMode;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import lombok.Data;
@Data public class SupplierPurchaseRequest {
    @NotNull(message = "Supplier ID is required") private Long supplierId;
    @NotNull(message = "Shop ID is required") private Long shopId;
    @NotBlank(message = "Description is required") private String description;
    private List<SupplierPurchaseItemRequest> items;
    @NotNull(message = "Total amount is required") private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private PaymentMode paymentMode;
    private LocalDate purchaseDate;
    private String invoiceNumber; private String notes;
    @NotNull(message = "requestedByUserId is required") private Long requestedByUserId;
}
