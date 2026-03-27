package com.shop.billing.dto.response;

import com.shop.billing.enums.UserRole;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UserResponse {
    private Long id;
    private String name;
    private String username;
    private UserRole role;
    private Long shopId;
    private String shopName;
    private boolean active;
    private LocalDateTime createdAt;
}
