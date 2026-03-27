package com.shop.billing.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ManualLedgerEntryRequest {

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotNull(message = "Entry date is required")
    private LocalDate entryDate;

    @NotBlank(message = "Entry type is required")
    @Pattern(regexp = "DEBIT|CREDIT", message = "Entry type must be DEBIT or CREDIT")
    private String entryType;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotBlank(message = "Description is required")
    private String description;

    private String reference;      // optional — old bill number, notebook page, etc.

    private Long createdByUserId;  // set from JWT
}
