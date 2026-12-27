package com.apexbank.loan.service;

import com.apexbank.loan.domain.DisbursementStatus;
import com.apexbank.loan.domain.LoanApplication;
import com.apexbank.loan.domain.LoanStatus;
import com.apexbank.loan.dto.LoanApplicationRequest;
import com.apexbank.loan.dto.LoanApplicationResponse;
import com.apexbank.loan.exception.LoanNotFoundException;
import com.apexbank.loan.repository.LoanApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanEvaluationServiceTest {

    @Mock
    private LoanApplicationRepository loanApplicationRepository;

    @InjectMocks
    private LoanEvaluationService loanEvaluationService;

    @Test
    void applyForLoan_eligibleApplicant_approvedAndDisbursed() {
        UUID loanId = UUID.randomUUID();
        LoanApplicationRequest request = new LoanApplicationRequest(
                "CUST-001",
                new BigDecimal("12000.00"),
                new BigDecimal("5000.00"),
                new BigDecimal("500.00"),
                720,
                12
        );

        when(loanApplicationRepository.save(any(LoanApplication.class))).thenAnswer(invocation -> {
            LoanApplication saved = invocation.getArgument(0);
            saved.setId(loanId);
            saved.setEvaluatedAt(Instant.now());
            return saved;
        });

        LoanApplicationResponse response = loanEvaluationService.applyForLoan(request);

        assertThat(response.loanId()).isEqualTo(loanId);
        assertThat(response.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(response.disbursementStatus()).isEqualTo(DisbursementStatus.DISBURSED);
        assertThat(response.debtToIncomeRatio()).isEqualByComparingTo("0.3000");
    }

    @Test
    void applyForLoan_lowCreditScore_rejected() {
        UUID loanId = UUID.randomUUID();
        LoanApplicationRequest request = new LoanApplicationRequest(
                "CUST-002",
                new BigDecimal("6000.00"),
                new BigDecimal("5000.00"),
                new BigDecimal("200.00"),
                580,
                12
        );

        when(loanApplicationRepository.save(any(LoanApplication.class))).thenAnswer(invocation -> {
            LoanApplication saved = invocation.getArgument(0);
            saved.setId(loanId);
            saved.setEvaluatedAt(Instant.now());
            return saved;
        });

        LoanApplicationResponse response = loanEvaluationService.applyForLoan(request);

        assertThat(response.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(response.disbursementStatus()).isEqualTo(DisbursementStatus.NOT_APPLICABLE);
        assertThat(response.decisionReason()).contains("credit score");
    }

    @Test
    void applyForLoan_highDti_rejected() {
        UUID loanId = UUID.randomUUID();
        LoanApplicationRequest request = new LoanApplicationRequest(
                "CUST-003",
                new BigDecimal("24000.00"),
                new BigDecimal("4000.00"),
                new BigDecimal("1000.00"),
                740,
                12
        );

        when(loanApplicationRepository.save(any(LoanApplication.class))).thenAnswer(invocation -> {
            LoanApplication saved = invocation.getArgument(0);
            saved.setId(loanId);
            saved.setEvaluatedAt(Instant.now());
            return saved;
        });

        LoanApplicationResponse response = loanEvaluationService.applyForLoan(request);

        assertThat(response.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(response.disbursementStatus()).isEqualTo(DisbursementStatus.NOT_APPLICABLE);
        assertThat(response.debtToIncomeRatio()).isEqualByComparingTo("0.7500");
        assertThat(response.decisionReason()).contains("debt-to-income");
    }

    @Test
    void getLoanStatus_existingLoan_returnsStatus() {
        UUID loanId = UUID.randomUUID();
        LoanApplication loan = LoanApplication.builder()
                .id(loanId)
                .applicantId("CUST-001")
                .requestedAmount(new BigDecimal("12000.00"))
                .creditScore(720)
                .debtToIncomeRatio(new BigDecimal("0.3000"))
                .status(LoanStatus.APPROVED)
                .disbursementStatus(DisbursementStatus.DISBURSED)
                .decisionReason("Approved")
                .evaluatedAt(Instant.now())
                .build();

        when(loanApplicationRepository.findById(loanId)).thenReturn(Optional.of(loan));

        LoanApplicationResponse response = loanEvaluationService.getLoanStatus(loanId);

        assertThat(response.loanId()).isEqualTo(loanId);
        assertThat(response.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(response.disbursementStatus()).isEqualTo(DisbursementStatus.DISBURSED);
    }

    @Test
    void getLoanStatus_nonExistentLoan_throwsNotFoundException() {
        UUID loanId = UUID.randomUUID();
        when(loanApplicationRepository.findById(loanId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loanEvaluationService.getLoanStatus(loanId))
                .isInstanceOf(LoanNotFoundException.class)
                .hasMessageContaining(loanId.toString());
    }
}
