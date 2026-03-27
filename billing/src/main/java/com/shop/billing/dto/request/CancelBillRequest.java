package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CancelBillRequest {

    @NotBlank(message = "Cancel reason is required")
    private String reason;

    /**
     * Only ADMIN can cancel bills.
     * STAFF → 403.
     */
    @NotNull(message = "requestedByUserId is required")
    private Long requestedByUserId;
}
