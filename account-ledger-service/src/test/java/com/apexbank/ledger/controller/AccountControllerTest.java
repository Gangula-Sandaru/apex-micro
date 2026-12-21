package com.apexbank.ledger.controller;

import com.apexbank.ledger.config.SecurityConfig;
import com.apexbank.ledger.domain.AccountStatus;
import com.apexbank.ledger.domain.AccountType;
import com.apexbank.ledger.dto.AccountResponse;
import com.apexbank.ledger.dto.CreateAccountRequest;
import com.apexbank.ledger.service.AccountService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
@Import(SecurityConfig.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AccountService accountService;

    @Test
    void createAccount_validRequest_returnsCreated() throws Exception {
        UUID accountId = UUID.randomUUID();
        Instant now = Instant.now();
        CreateAccountRequest request = new CreateAccountRequest(
                "CUST-001",
                AccountType.SAVINGS,
                "USD",
                new BigDecimal("1000.00")
        );
        AccountResponse response = new AccountResponse(
                accountId,
                "CUST-001",
                "APX-1234567890AB",
                AccountType.SAVINGS,
                "USD",
                new BigDecimal("1000.00"),
                AccountStatus.ACTIVE,
                now
        );

        when(accountService.createAccount(any(CreateAccountRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountId").value(accountId.toString()))
                .andExpect(jsonPath("$.customerId").value("CUST-001"))
                .andExpect(jsonPath("$.accountNumber").value("APX-1234567890AB"))
                .andExpect(jsonPath("$.accountType").value("SAVINGS"))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.balance").value(1000.00))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void createAccount_invalidRequest_returnsBadRequestProblemDetail() throws Exception {
        CreateAccountRequest invalidRequest = new CreateAccountRequest(
                "",
                AccountType.CHECKING,
                "US",
                new BigDecimal("-5.00")
        );

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }
}
