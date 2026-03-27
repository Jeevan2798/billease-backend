package com.shop.billing.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class StockPurchaseRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    @NotNull(message = "Shop ID is required")
    private Long shopId;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.001", message = "Quantity must be greater than 0")
    private BigDecimal quantity;

    private BigDecimal purchasePricePerUnit;

    private String supplierName;

    private String notes;

    /** 3.1 Audit — admin who is recording this purchase */
    @NotNull(message = "Performed by user ID is required")
    private Long performedByUserId;

}
