package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ShopRequest {

    @NotBlank(message = "Shop name is required")
    private String name;

    private String address;
    private String gstNumber;

    @NotBlank(message = "Phone is required")
    private String phone;

    /**
     * ID of the user performing this action.
     * Must be an ADMIN — STAFF users will receive 403.
     */
    @NotNull(message = "requestedByUserId is required")
    private Long requestedByUserId;
}
