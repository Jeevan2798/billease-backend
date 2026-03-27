package com.shop.billing.dto.response;

import com.shop.billing.enums.BillStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class BillResponse {
    private Long id;
    private String invoiceNumber;
    private Long shopId;
    private String shopName;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private String createdByName;
    private List<BillItemResponse> items;
    private BigDecimal subtotal;
    private BigDecimal discountPercent;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal balanceAmount;
    private BillStatus status;
    private boolean manualEntry;
    private String cancelReason;
    private LocalDateTime createdAt;
}
