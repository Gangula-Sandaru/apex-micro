package com.apexbank.ledger.service;

import com.apexbank.ledger.domain.AccountStatus;
import com.apexbank.ledger.domain.LedgerAccount;
import com.apexbank.ledger.dto.AccountBalanceResponse;
import com.apexbank.ledger.dto.AccountResponse;
import com.apexbank.ledger.dto.CreateAccountRequest;
import com.apexbank.ledger.exception.AccountNotFoundException;
import com.apexbank.ledger.repository.LedgerAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final LedgerAccountRepository ledgerAccountRepository;

    /**
     * Creates an active customer ledger account with an initial balance and generated account number.
     */
    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        String accountNumber = "APX-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);

        LedgerAccount account = LedgerAccount.builder()
                .customerId(request.customerId())
                .accountNumber(accountNumber)
                .accountType(request.accountType())
                .currency(request.currency().toUpperCase(Locale.ROOT))
                .balance(request.initialDeposit())
                .status(AccountStatus.ACTIVE)
                .build();

        LedgerAccount saved = ledgerAccountRepository.save(account);
        return AccountResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public AccountBalanceResponse getAccountBalance(UUID accountId) {
        LedgerAccount account = ledgerAccountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        return AccountBalanceResponse.from(account);
    }
}
