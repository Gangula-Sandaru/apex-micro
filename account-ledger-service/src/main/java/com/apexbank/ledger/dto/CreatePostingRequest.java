package com.apexbank.ledger.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreatePostingRequest(
        @NotBlank(message = "Reference ID is required")
        @Size(max = 128, message = "Reference ID must not exceed 128 characters")
        String referenceId,

        @NotNull(message = "Debit account ID is required")
        UUID debitAccountId,

        @NotNull(message = "Credit account ID is required")
        UUID creditAccountId,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        BigDecimal amount,

        @NotBlank(message = "Currency is required")
        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
        String currency,

        @Size(max = 255, message = "Description must not exceed 255 characters")
        String description
) {
}
