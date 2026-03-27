package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data @Builder
public class AttendanceSummaryResponse {
    private Long employeeId;
    private String employeeName;
    private LocalDate fromDate;
    private LocalDate toDate;
    private long totalDays;
    private long presentDays;
    private long absentDays;
    private long halfDays;
    private long paidLeaveDays;
    private long unpaidLeaveDays;
    private double attendancePercent;
    private List<AttendanceResponse> records;
}
