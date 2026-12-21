package com.apexbank.ledger.dto;

import com.apexbank.ledger.domain.AccountStatus;
import com.apexbank.ledger.domain.LedgerAccount;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountBalanceResponse(
        UUID accountId,
        String accountNumber,
        String currency,
        BigDecimal balance,
        AccountStatus status,
        Instant updatedAt
) {
    public static AccountBalanceResponse from(LedgerAccount account) {
        return new AccountBalanceResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getCurrency(),
                account.getBalance(),
                account.getStatus(),
                account.getUpdatedAt()
        );
    }
}
