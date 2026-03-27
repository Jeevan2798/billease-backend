package com.shop.billing.dto.request;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data
public class UpdateShopStatusRequest {
    @NotNull private Long requestedByUserId;
    @NotNull private Boolean active;
    private String reason;
}
