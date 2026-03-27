package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ShopResponse {
    private Long id;
    private String name;
    private String address;
    private String gstNumber;
    private Integer activeUserCount;
    private String phone;
}
