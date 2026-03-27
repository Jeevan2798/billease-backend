package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class SalesReportResponse {
    private LocalDate fromDate;
    private LocalDate toDate;
    private long totalBills;
    private long cancelledBills;
    private BigDecimal totalRevenue;
    private BigDecimal totalDiscount;
    private BigDecimal totalPaid;
    private BigDecimal totalOutstanding;
}
