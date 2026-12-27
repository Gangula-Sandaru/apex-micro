package com.apexbank.loan.service;

import com.apexbank.loan.domain.DisbursementStatus;
import com.apexbank.loan.domain.LoanApplication;
import com.apexbank.loan.domain.LoanStatus;
import com.apexbank.loan.dto.LoanApplicationRequest;
import com.apexbank.loan.dto.LoanApplicationResponse;
import com.apexbank.loan.exception.LoanNotFoundException;
import com.apexbank.loan.repository.LoanApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoanEvaluationService {

    private static final int MIN_CREDIT_SCORE = 650;
    private static final BigDecimal MAX_DTI_RATIO = new BigDecimal("0.4000");

    private final LoanApplicationRepository loanApplicationRepository;

    /**
     * Evaluates a micro-loan application using credit score and debt-to-income (DTI)
     * thresholds for instant decisioning and disbursement.
     */
    @Transactional
    public LoanApplicationResponse applyForLoan(LoanApplicationRequest request) {
        BigDecimal estimatedMonthlyInstallment = request.requestedAmount()
                .divide(BigDecimal.valueOf(request.termMonths()), 4, RoundingMode.HALF_UP);

        BigDecimal totalMonthlyObligation = request.existingMonthlyDebt().add(estimatedMonthlyInstallment);
        BigDecimal dtiRatio = totalMonthlyObligation
                .divide(request.monthlyIncome(), 4, RoundingMode.HALF_UP);

        boolean creditOk = request.creditScore() >= MIN_CREDIT_SCORE;
        boolean dtiOk = dtiRatio.compareTo(MAX_DTI_RATIO) <= 0;

        LoanStatus status;
        DisbursementStatus disbursementStatus;
        String decisionReason;

        if (creditOk && dtiOk) {
            status = LoanStatus.APPROVED;
            disbursementStatus = DisbursementStatus.DISBURSED;
            decisionReason = "Approved and instantly disbursed: credit score and DTI within policy limits";
        } else if (!creditOk) {
            status = LoanStatus.REJECTED;
            disbursementStatus = DisbursementStatus.NOT_APPLICABLE;
            decisionReason = "Rejected: credit score below minimum threshold (" + MIN_CREDIT_SCORE + ")";
        } else {
            status = LoanStatus.REJECTED;
            disbursementStatus = DisbursementStatus.NOT_APPLICABLE;
            decisionReason = "Rejected: debt-to-income ratio exceeds policy limit (0.40)";
        }

        LoanApplication application = LoanApplication.builder()
                .applicantId(request.applicantId())
                .requestedAmount(request.requestedAmount())
                .monthlyIncome(request.monthlyIncome())
                .existingMonthlyDebt(request.existingMonthlyDebt())
                .creditScore(request.creditScore())
                .termMonths(request.termMonths())
                .debtToIncomeRatio(dtiRatio)
                .status(status)
                .disbursementStatus(disbursementStatus)
                .decisionReason(decisionReason)
                .build();

        LoanApplication saved = loanApplicationRepository.save(application);
        return LoanApplicationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse getLoanStatus(UUID loanId) {
        LoanApplication loan = loanApplicationRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(loanId));
        return LoanApplicationResponse.from(loan);
    }
}
