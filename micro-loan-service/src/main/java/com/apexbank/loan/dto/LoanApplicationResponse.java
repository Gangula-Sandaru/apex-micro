package com.apexbank.loan.dto;

import com.apexbank.loan.domain.DisbursementStatus;
import com.apexbank.loan.domain.LoanApplication;
import com.apexbank.loan.domain.LoanStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LoanApplicationResponse(
        UUID loanId,
        String applicantId,
        BigDecimal requestedAmount,
        Integer creditScore,
        BigDecimal debtToIncomeRatio,
        LoanStatus status,
        DisbursementStatus disbursementStatus,
        String decisionReason,
        Instant evaluatedAt
) {
    public static LoanApplicationResponse from(LoanApplication loan) {
        return new LoanApplicationResponse(
                loan.getId(),
                loan.getApplicantId(),
                loan.getRequestedAmount(),
                loan.getCreditScore(),
                loan.getDebtToIncomeRatio(),
                loan.getStatus(),
                loan.getDisbursementStatus(),
                loan.getDecisionReason(),
                loan.getEvaluatedAt()
        );
    }
}
