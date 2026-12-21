package com.apexbank.ledger.exception;

import java.util.UUID;

public class PostingNotFoundException extends RuntimeException {

    public PostingNotFoundException(UUID postingId) {
        super("Ledger posting not found: " + postingId);
    }
}
