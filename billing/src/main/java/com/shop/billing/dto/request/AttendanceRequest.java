package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class AttendanceRequest {

    @NotNull(message = "Shop ID is required")
    private Long shopId;

    @NotNull(message = "Date is required")
    private LocalDate attendanceDate;

    /** Bulk marking — list of records for the day */
    @NotNull
    private List<AttendanceRecord> records;

    private Long markedByUserId;   // set from JWT

    @Data
    public static class AttendanceRecord {
        private Long employeeId;
        /** PRESENT / ABSENT / HALF_DAY / PAID_LEAVE / UNPAID_LEAVE / HOLIDAY */
        private String status;
        private String notes;
    }
}
