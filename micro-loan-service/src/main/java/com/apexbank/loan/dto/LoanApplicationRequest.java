package com.apexbank.loan.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record LoanApplicationRequest(
        @NotBlank(message = "Applicant ID is required")
        String applicantId,

        @NotNull(message = "Requested amount is required")
        @DecimalMin(value = "100.00", message = "Minimum loan amount is 100.00")
        @DecimalMax(value = "500000.00", message = "Maximum micro-loan amount is 500000.00")
        BigDecimal requestedAmount,

        @NotNull(message = "Monthly income is required")
        @DecimalMin(value = "1.00", message = "Monthly income must be greater than zero")
        BigDecimal monthlyIncome,

        @NotNull(message = "Existing monthly debt is required")
        @DecimalMin(value = "0.00", message = "Existing monthly debt cannot be negative")
        BigDecimal existingMonthlyDebt,

        @NotNull(message = "Credit score is required")
        @Min(value = 300, message = "Credit score must be at least 300")
        @Max(value = 850, message = "Credit score must not exceed 850")
        Integer creditScore,

        @NotNull(message = "Term in months is required")
        @Min(value = 3, message = "Minimum loan term is 3 months")
        @Max(value = 60, message = "Maximum loan term is 60 months")
        Integer termMonths
) {
}
