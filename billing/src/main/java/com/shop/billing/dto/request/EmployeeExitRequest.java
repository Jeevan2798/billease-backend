package com.shop.billing.dto.request;

import lombok.Data;
import java.time.LocalDate;

@Data
public class EmployeeExitRequest {
    private LocalDate exitDate;
    private String exitReason;
    private Long performedByUserId;
}
