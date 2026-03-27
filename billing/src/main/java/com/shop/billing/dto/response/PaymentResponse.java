package com.shop.billing.dto.response;

import com.shop.billing.enums.PaymentMode;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentResponse {
    private Long id;
    private Long billId;
    private String invoiceNumber;
    private Long customerId;
    private String customerName;
    private BigDecimal amount;
    private PaymentMode paymentMode;
    private String notes;
    private LocalDateTime createdAt;
}
