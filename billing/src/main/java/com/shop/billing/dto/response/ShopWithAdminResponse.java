package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data @Builder
public class ShopWithAdminResponse {
    private Long   shopId;
    private String shopName;
    private String shopAddress;
    private String shopPhone;
    private String shopGstNumber;
    private boolean shopActive;
    private Long   adminUserId;
    private String adminUsername;
    private String adminName;
    private LocalDateTime createdAt;
}
