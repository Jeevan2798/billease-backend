package com.shop.billing.dto.response;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

/** Full shop detail for the admin portal — includes users and stats. */
@Data @Builder
public class ShopAdminResponse {
    private Long   id;
    private String name;
    private String address;
    private String phone;
    private String gstNumber;
    private boolean active;
    private LocalDateTime createdAt;
    private int    userCount;
    private List<UserResponse> users;
}
