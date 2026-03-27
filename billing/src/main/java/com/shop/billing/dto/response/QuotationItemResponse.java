package com.shop.billing.dto.response;
import lombok.*; import java.math.BigDecimal;
@Data @Builder public class QuotationItemResponse {
    private Long id; private Long productId; private String productName;
    private BigDecimal quantity; private String unit;
    private BigDecimal unitPrice; private BigDecimal totalPrice;
}
