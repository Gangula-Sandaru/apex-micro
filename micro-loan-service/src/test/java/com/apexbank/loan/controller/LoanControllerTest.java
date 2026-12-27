package com.apexbank.loan.controller;

import com.apexbank.loan.config.SecurityConfig;
import com.apexbank.loan.domain.DisbursementStatus;
import com.apexbank.loan.domain.LoanStatus;
import com.apexbank.loan.dto.LoanApplicationRequest;
import com.apexbank.loan.dto.LoanApplicationResponse;
import com.apexbank.loan.exception.GlobalExceptionHandler;
import com.apexbank.loan.exception.LoanNotFoundException;
import com.apexbank.loan.service.LoanEvaluationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = LoanController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class LoanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private LoanEvaluationService loanEvaluationService;

    @Test
    void applyForLoan_returnsCreatedResponse() throws Exception {
        UUID loanId = UUID.randomUUID();
        LoanApplicationRequest request = new LoanApplicationRequest(
                "user-101",
                new BigDecimal("12000.00"),
                new BigDecimal("5000.00"),
                new BigDecimal("500.00"),
                740,
                12
        );
        LoanApplicationResponse response = new LoanApplicationResponse(
                loanId,
                "user-101",
                new BigDecimal("12000.00"),
                740,
                new BigDecimal("0.3000"),
                LoanStatus.APPROVED,
                DisbursementStatus.DISBURSED,
                "Approved and instantly disbursed",
                Instant.now()
        );

        when(loanEvaluationService.applyForLoan(any(LoanApplicationRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/loans/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.loanId").value(loanId.toString()))
                .andExpect(jsonPath("$.applicantId").value("user-101"))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.disbursementStatus").value("DISBURSED"));
    }

    @Test
    void applyForLoan_returnsBadRequest_whenValidationFails() throws Exception {
        LoanApplicationRequest invalid = new LoanApplicationRequest(
                "",
                new BigDecimal("50.00"),
                new BigDecimal("5000.00"),
                new BigDecimal("0.00"),
                200,
                1
        );

        mockMvc.perform(post("/api/v1/loans/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void getLoanStatus_returnsLoan_whenFound() throws Exception {
        UUID loanId = UUID.randomUUID();
        LoanApplicationResponse response = new LoanApplicationResponse(
                loanId,
                "user-101",
                new BigDecimal("12000.00"),
                740,
                new BigDecimal("0.3000"),
                LoanStatus.APPROVED,
                DisbursementStatus.DISBURSED,
                "Approved and instantly disbursed",
                Instant.now()
        );

        when(loanEvaluationService.getLoanStatus(loanId)).thenReturn(response);

        mockMvc.perform(get("/api/v1/loans/{loanId}", loanId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loanId").value(loanId.toString()))
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void getLoanStatus_returnsNotFound_whenMissing() throws Exception {
        UUID loanId = UUID.randomUUID();
        when(loanEvaluationService.getLoanStatus(loanId)).thenThrow(new LoanNotFoundException(loanId));

        mockMvc.perform(get("/api/v1/loans/{loanId}", loanId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Loan application not found: " + loanId));
    }
}
