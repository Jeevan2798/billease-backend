package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CustomerRequest {

    @NotBlank(message = "Customer name is required")
    @Size(max = 255, message = "Name too long")
    private String name;

    @Size(max = 20, message = "Phone number too long")
    private String phone;

    private String address;

    @NotNull(message = "Shop ID is required")
    private Long shopId;

    /** 3.1 Audit — who is creating/updating this customer */
    @NotNull(message = "Performed by user ID is required")
    private Long performedByUserId;
}
