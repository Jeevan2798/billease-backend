package com.shop.billing.dto.response;
import lombok.*;
import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @Builder public class SupplierResponse {
    private Long id; private String name; private String phone;
    private String email; private String address; private String gstNumber;
    private BigDecimal outstandingBalance; private Long shopId;
    private boolean active; private LocalDateTime createdAt;
}
