package com.shop.billing.dto.response;

import com.shop.billing.enums.UserRole;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthResponse {

    // Tokens
    private String  accessToken;
    private String  refreshToken;
    private long    expiresInMs;

    // User info (so frontend doesn't need a second /me call)
    private Long     userId;
    private String   name;
    private String   username;
    private UserRole role;
    private Long     shopId;
    private String   shopName;
}
