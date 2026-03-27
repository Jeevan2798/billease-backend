package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder
public class EmployeeResponse {
    private Long id;
    private String name;
    private String phone;
    private String role;
    private BigDecimal monthlySalary;
    private LocalDate joinDate;
    private LocalDate exitDate;
    private String exitReason;
    private Long shopId;
    private boolean active;
    private LocalDateTime createdAt;
}
