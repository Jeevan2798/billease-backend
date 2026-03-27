package com.shop.billing.dto.response;
import com.shop.billing.enums.ExpenseType; import com.shop.billing.enums.PaymentMode;
import lombok.*; import java.math.BigDecimal; import java.time.LocalDate; import java.time.LocalDateTime;
@Data @Builder public class ExpenseResponse {
    private Long id; private Long shopId; private Long categoryId;
    private String categoryName; private String categoryColor;
    private String description; private BigDecimal amount;
    private PaymentMode paymentMode; private ExpenseType expenseType;
    private LocalDate expenseDate; private String paidTo; private String notes;
    private String createdByName; private LocalDateTime createdAt;
}
