package com.apexbank.ledger.dto;

import com.apexbank.ledger.domain.LedgerPosting;
import com.apexbank.ledger.domain.PostingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PostingResponse(
        UUID postingId,
        String referenceId,
        UUID debitAccountId,
        UUID creditAccountId,
        BigDecimal amount,
        String currency,
        String description,
        PostingStatus status,
        Instant postedAt,
        boolean idempotentReplay
) {
    public static PostingResponse from(LedgerPosting posting, boolean idempotentReplay) {
        return new PostingResponse(
                posting.getId(),
                posting.getReferenceId(),
                posting.getDebitAccountId(),
                posting.getCreditAccountId(),
                posting.getAmount(),
                posting.getCurrency(),
                posting.getDescription(),
                posting.getStatus(),
                posting.getPostedAt(),
                idempotentReplay
        );
    }
}
