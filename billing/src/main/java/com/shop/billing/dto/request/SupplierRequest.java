package com.shop.billing.dto.request;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data public class SupplierRequest {
    @NotBlank(message = "Name is required") private String name;
    private String phone; private String email; private String address; private String gstNumber;
    @NotNull(message = "Shop ID is required") private Long shopId;
    @NotNull(message = "requestedByUserId is required") private Long requestedByUserId;
}
