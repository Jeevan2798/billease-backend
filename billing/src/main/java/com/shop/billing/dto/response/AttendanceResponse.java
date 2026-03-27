package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder
public class AttendanceResponse {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeRole;
    private LocalDate attendanceDate;
    private String status;
    private String notes;
    private Long shopId;
    private LocalDateTime createdAt;
}
