package com.shop.billing.dto.response;
import lombok.*; import java.math.BigDecimal; import java.time.LocalDate; import java.util.List;
@Data @Builder public class LedgerResponse {
    private String entityName;   // customer name / supplier name / shop name
    private LocalDate fromDate; private LocalDate toDate;
    private BigDecimal openingBalance;
    private BigDecimal totalDebit; private BigDecimal totalCredit;
    private BigDecimal closingBalance;
    private List<LedgerEntryResponse> entries;
}
