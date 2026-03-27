package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class EmployeeRequest {

    @NotBlank(message = "Employee name is required")
    @Size(max = 100, message = "Name too long")
    private String name;

    private String phone;

    @Size(max = 50)
    private String role;          // Cashier, Delivery, Manager, etc.

    private BigDecimal monthlySalary;

    private LocalDate joinDate;

    @NotNull(message = "Shop ID is required")
    private Long shopId;

    private Long performedByUserId;  // set from JWT
}
