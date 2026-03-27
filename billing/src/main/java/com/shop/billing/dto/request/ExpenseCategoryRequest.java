package com.shop.billing.dto.request;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data public class ExpenseCategoryRequest {
    @NotBlank(message = "Category name is required") private String name;
    private String description; private String color;
    @NotNull private Long shopId;
    @NotNull private Long requestedByUserId;
}
