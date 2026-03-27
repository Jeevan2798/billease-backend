package com.shop.billing.dto.response;
import lombok.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @Builder public class LedgerEntryResponse {
    private LocalDateTime date;
    private String type;         // "BILL", "PAYMENT", "PURCHASE", "SUPPLIER_PAYMENT", "EXPENSE"
    private String reference;    // invoice/quotation number
    private String description;
    private BigDecimal debit;    // amount going OUT or amount owed
    private BigDecimal credit;   // amount coming IN or amount paid
    private BigDecimal balance;  // running balance
}
