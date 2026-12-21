package com.apexbank.ledger.service;

import com.apexbank.ledger.domain.AccountStatus;
import com.apexbank.ledger.domain.AccountType;
import com.apexbank.ledger.domain.LedgerAccount;
import com.apexbank.ledger.dto.AccountBalanceResponse;
import com.apexbank.ledger.dto.AccountResponse;
import com.apexbank.ledger.dto.CreateAccountRequest;
import com.apexbank.ledger.exception.AccountNotFoundException;
import com.apexbank.ledger.repository.LedgerAccountRepository;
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

    @Test
    void getAccountBalance_existingAccount_returnsBalance() {
        UUID accountId = UUID.randomUUID();
        Instant now = Instant.now();
        LedgerAccount account = LedgerAccount.builder()
                .id(accountId)
                .customerId("CUST-001")
                .accountNumber("APX-1234567890AB")
                .accountType(AccountType.SAVINGS)
                .currency("LKR")
                .balance(new BigDecimal("4500.00"))
                .status(AccountStatus.ACTIVE)
                .createdAt(now)
                .updatedAt(now)
                .build();

        when(ledgerAccountRepository.findById(accountId)).thenReturn(Optional.of(account));

        AccountBalanceResponse response = accountService.getAccountBalance(accountId);

        assertThat(response.accountId()).isEqualTo(accountId);
        assertThat(response.accountNumber()).isEqualTo("APX-1234567890AB");
        assertThat(response.currency()).isEqualTo("LKR");
        assertThat(response.balance()).isEqualByComparingTo("4500.00");
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(response.updatedAt()).isEqualTo(now);
    }

    @Test
    void getAccountBalance_nonExistentAccount_throwsNotFoundException() {
        UUID accountId = UUID.randomUUID();
        when(ledgerAccountRepository.findById(accountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccountBalance(accountId))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining(accountId.toString());
    }
}
