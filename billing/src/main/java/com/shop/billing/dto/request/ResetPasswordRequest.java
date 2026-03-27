package com.shop.billing.dto.request;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
@Data
public class ResetPasswordRequest {
    @NotNull private Long requestedByUserId;
    @NotBlank
    @Size(min = 8, max = 100, message = "Password must be 8-100 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_#\\-])[A-Za-z\\d@$!%*?&_#\\-]{8,}$",
        message = "Password must contain at least: 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character"
    )
    private String newPassword;
}
