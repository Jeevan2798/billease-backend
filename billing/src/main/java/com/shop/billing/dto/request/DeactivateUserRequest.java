package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DeactivateUserRequest {

    /**
     * ID of the user performing the deactivation.
     * Must be ADMIN. Cannot be the same as targetUserId.
     */
    @NotNull(message = "requestedByUserId is required")
    private Long requestedByUserId;
}
