package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class CustomerResponse {
    private Long id;
    private String name;
    private String phone;
    private String address;
    private BigDecimal outstandingCredit;
    private Long shopId;
    private boolean active;
    private LocalDateTime createdAt;
}
