package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "Username is required")
    @Size(max = 100, message = "Username too long")
    private String username;

    @NotBlank(message = "Password is required")
    @Size(max = 200, message = "Password too long")
    private String password;

    /**
     * Shop name — required for billing app login.
     * Not required for SUPER_ADMIN (admin portal login).
     * The backend verifies the user actually belongs to this shop.
     */
    @Size(max = 100, message = "Shop name too long")
    private String shopName;

    /** Legacy field — kept for backward compatibility. Use shopName instead. */
    private Long shopId;
}
