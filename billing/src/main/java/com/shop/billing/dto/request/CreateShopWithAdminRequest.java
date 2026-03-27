package com.shop.billing.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Used by SUPER_ADMIN to create a shop and its first admin user in one call. */
@Data
public class CreateShopWithAdminRequest {

    // ── Shop details ──────────────────────────────────────────────────────────

    @NotBlank(message = "Shop name is required")
    @Size(min = 2, max = 100, message = "Shop name must be 2–100 characters")
    private String shopName;

    @Size(max = 500, message = "Address cannot exceed 500 characters")
    private String shopAddress;

    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Phone must be a valid 10-digit Indian mobile number starting with 6–9")
    private String shopPhone;

    /**
     * GST Number format: 2-digit state code + 10-char PAN + 1 entity number + Z + 1 checksum
     * e.g. 29ABCDE1234F1Z5
     * Optional — leave blank if not registered.
     */
    @Pattern(
        regexp = "^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$",
        message = "GST number must be in format: 29ABCDE1234F1Z5 (15 characters). Leave blank if not applicable."
    )
    private String shopGstNumber;

    // ── Admin user for this shop ───────────────────────────────────────────────

    @NotBlank(message = "Admin username is required")
    @Size(min = 3, max = 50, message = "Username must be 3–50 characters")
    @Pattern(
        regexp = "^[a-zA-Z0-9_.\\-]+$",
        message = "Username can only contain letters, numbers, underscore ( _ ), dot ( . ), or hyphen ( - )"
    )
    private String adminUsername;

    @NotBlank(message = "Admin name is required")
    @Size(min = 2, max = 100, message = "Admin name must be 2–100 characters")
    private String adminName;

    @NotBlank(message = "Admin password is required")
    @Size(min = 8, max = 100, message = "Password must be 8–100 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_#\\-])[A-Za-z\\d@$!%*?&_#\\-]{8,}$",
        message = "Password must contain at least: 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character (@$!%*?&_#-)"
    )
    private String adminPassword;

    @Pattern(regexp = "^$|^[6-9]\\d{9}$", message = "Phone must be a valid 10-digit Indian mobile number")
    private String adminPhone;

    // Set from JWT by controller — never from client
    private Long requestedByUserId;
}
