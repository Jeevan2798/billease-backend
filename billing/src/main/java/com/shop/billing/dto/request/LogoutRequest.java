package com.shop.billing.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LogoutRequest {

    /**
     * When true, ALL refresh tokens for this user are revoked (logout from all devices).
     * When false, only the provided refreshToken is revoked.
     */
    private boolean logoutAll = false;

    /**
     * Required when logoutAll=false.
     * Validated in AuthService — if logoutAll is false and this is null/blank,
     * the logout is still processed but only the server-side session ends;
     * no specific token is revoked (safe degradation).
     */
    @Size(max = 512, message = "Refresh token too long")
    private String refreshToken;
}
