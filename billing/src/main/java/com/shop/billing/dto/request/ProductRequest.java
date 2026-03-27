package com.shop.billing.dto.request;

import com.shop.billing.enums.MeasurementUnit;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    private String name;

    private String category;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    private BigDecimal price;

    @NotNull(message = "Stock quantity is required")
    @DecimalMin(value = "0.0", message = "Stock quantity cannot be negative")
    private BigDecimal stockQuantity;

    @NotNull(message = "Unit is required")
    private MeasurementUnit unit;

    @NotNull(message = "Low stock threshold is required")
    @DecimalMin(value = "0.0", message = "Low stock threshold cannot be negative")
    private BigDecimal lowStockThreshold;

    @NotNull(message = "Shop ID is required")
    private Long shopId;

    /** 3.1 Audit — who is creating/updating this product */
    @NotNull(message = "Performed by user ID is required")
    private Long performedByUserId;
}
