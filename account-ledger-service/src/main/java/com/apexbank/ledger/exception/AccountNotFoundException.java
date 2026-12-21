package com.apexbank.ledger.exception;

import java.util.UUID;

public class AccountNotFoundException extends RuntimeException {

    public AccountNotFoundException(UUID accountId) {
        super("Ledger account not found: " + accountId);
    }
}
