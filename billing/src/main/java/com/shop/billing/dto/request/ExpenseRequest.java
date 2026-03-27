package com.shop.billing.dto.request;
import com.shop.billing.enums.ExpenseType; import com.shop.billing.enums.PaymentMode;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal; import java.time.LocalDate; import lombok.Data;
@Data public class ExpenseRequest {
    @NotNull private Long shopId;
    @NotNull(message = "Category is required") private Long categoryId;
    @NotBlank(message = "Description is required") private String description;
    @NotNull(message = "Amount is required") private BigDecimal amount;
    @NotNull private PaymentMode paymentMode;
    private ExpenseType expenseType = ExpenseType.SHOP;
    @NotNull(message = "Expense date is required") private LocalDate expenseDate;
    private String paidTo; private String notes;
    @NotNull private Long requestedByUserId;

}
