package com.apexbank.ledger.service;

import com.apexbank.ledger.domain.AccountStatus;
import com.apexbank.ledger.domain.AccountType;
import com.apexbank.ledger.domain.LedgerAccount;
import com.apexbank.ledger.dto.AccountResponse;
import com.apexbank.ledger.dto.CreateAccountRequest;
import com.apexbank.ledger.repository.LedgerAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private LedgerAccountRepository ledgerAccountRepository;

    @InjectMocks
    private AccountService accountService;

    @Test
    void createAccount_validRequest_createsActiveAccount() {
        UUID accountId = UUID.randomUUID();
        CreateAccountRequest request = new CreateAccountRequest(
                "CUST-001",
                AccountType.SAVINGS,
                "usd",
                new BigDecimal("1000.00")
        );

        when(ledgerAccountRepository.save(any(LedgerAccount.class))).thenAnswer(invocation -> {
            LedgerAccount saved = invocation.getArgument(0);
            saved.setId(accountId);
            saved.setCreatedAt(Instant.now());
            return saved;
        });

        AccountResponse response = accountService.createAccount(request);

        assertThat(response.accountId()).isEqualTo(accountId);
        assertThat(response.customerId()).isEqualTo("CUST-001");
        assertThat(response.accountNumber()).startsWith("APX-").hasSize(16);
        assertThat(response.accountType()).isEqualTo(AccountType.SAVINGS);
        assertThat(response.currency()).isEqualTo("USD");
        assertThat(response.balance()).isEqualByComparingTo("1000.00");
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
    }
}
