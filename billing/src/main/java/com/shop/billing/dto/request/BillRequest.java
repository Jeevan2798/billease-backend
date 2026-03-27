package com.shop.billing.dto.request;

import com.shop.billing.enums.PaymentMode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class BillRequest {

    @NotNull(message = "Shop ID is required")
    private Long shopId;

    private Long customerId;

    @NotNull(message = "Created by user ID is required")
    private Long createdByUserId;

    @NotNull(message = "At least one item is required")
    @Size(min = 1, message = "At least one item is required")
    private List<BillItemRequest> items;

    private BigDecimal discountPercent = BigDecimal.ZERO;

    private BigDecimal paidAmount = BigDecimal.ZERO;

    private PaymentMode paymentMode;

    private boolean isManualEntry = false;

    private String manualInvoiceNumber;
}
