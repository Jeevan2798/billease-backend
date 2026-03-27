package com.shop.billing.dto.response;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data @Builder
public class AdminPortalStatsResponse {
    private long totalShops;
    private long activeShops;
    private long totalUsers;
    private long activeUsers;
    private List<ShopWithAdminResponse> shops;
}
