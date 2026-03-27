package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserRequest {

    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be 2–100 characters")
    private String name;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be 3–50 characters")
    @Pattern(
        regexp = "^[a-zA-Z0-9_.\\-]+$",
        message = "Username can only contain letters, numbers, underscore ( _ ), dot ( . ), or hyphen ( - )"
    )
    private String username;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be 8–100 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_#\\-])[A-Za-z\\d@$!%*?&_#\\-]{8,}$",
        message = "Password must contain at least: 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character (@$!%*?&_#-)"
    )
    private String password;

    /** ADMIN or STAFF */
    private String role = "STAFF";

    @NotNull(message = "Shop ID is required")
    private Long shopId;

    /** Set from JWT by controller — never from client */
    private Long requestedByUserId;
}
