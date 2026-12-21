package com.apexbank.ledger.service;

import com.apexbank.ledger.domain.AccountStatus;
import com.apexbank.ledger.domain.LedgerAccount;
import com.apexbank.ledger.domain.LedgerPosting;
import com.apexbank.ledger.domain.PostingStatus;
import com.apexbank.ledger.dto.CreatePostingRequest;
import com.apexbank.ledger.dto.PostingResponse;
import com.apexbank.ledger.exception.AccountNotFoundException;
import com.apexbank.ledger.exception.PostingNotFoundException;
import com.apexbank.ledger.repository.LedgerAccountRepository;
import com.apexbank.ledger.repository.LedgerPostingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LedgerPostingService {

    private final LedgerAccountRepository ledgerAccountRepository;
    private final LedgerPostingRepository ledgerPostingRepository;

    /**
     * Executes an atomic double-entry debit/credit posting between two active accounts
     * with idempotency on referenceId and deterministic pessimistic row locking.
     */
    @Transactional
    public PostingResponse createPosting(CreatePostingRequest request) {
        Optional<LedgerPosting> existing = ledgerPostingRepository.findByReferenceId(request.referenceId());
        if (existing.isPresent()) {
            return PostingResponse.from(existing.get(), true);
        }

        UUID debitId = request.debitAccountId();
        UUID creditId = request.creditAccountId();
        if (debitId.equals(creditId)) {
            throw new IllegalArgumentException("Debit and credit accounts must be different");
        }

        // Lock accounts in deterministic UUID order to prevent concurrent transfer deadlocks
        boolean debitFirst = debitId.compareTo(creditId) < 0;
        UUID firstId = debitFirst ? debitId : creditId;
        UUID secondId = debitFirst ? creditId : debitId;

        LedgerAccount firstAccount = lockAccount(firstId);
        LedgerAccount secondAccount = lockAccount(secondId);

        LedgerAccount debitAccount = debitFirst ? firstAccount : secondAccount;
        LedgerAccount creditAccount = debitFirst ? secondAccount : firstAccount;

        validateAccountActive(debitAccount);
        validateAccountActive(creditAccount);

        String currency = request.currency().toUpperCase(Locale.ROOT);
        if (!currency.equals(debitAccount.getCurrency()) || !currency.equals(creditAccount.getCurrency())) {
            throw new IllegalArgumentException("Posting currency must match both debit and credit account currencies");
        }

        if (debitAccount.getBalance().compareTo(request.amount()) < 0) {
            throw new IllegalStateException("Insufficient balance in debit account: " + debitId);
        }

        debitAccount.setBalance(debitAccount.getBalance().subtract(request.amount()));
        creditAccount.setBalance(creditAccount.getBalance().add(request.amount()));

        ledgerAccountRepository.save(debitAccount);
        ledgerAccountRepository.save(creditAccount);

        LedgerPosting posting = LedgerPosting.builder()
                .referenceId(request.referenceId())
                .debitAccountId(debitId)
                .creditAccountId(creditId)
                .amount(request.amount())
                .currency(currency)
                .description(request.description())
                .status(PostingStatus.POSTED)
                .build();

        LedgerPosting saved = ledgerPostingRepository.save(posting);
        return PostingResponse.from(saved, false);
    }

    @Transactional(readOnly = true)
    public PostingResponse getPosting(UUID postingId) {
        LedgerPosting posting = ledgerPostingRepository.findById(postingId)
                .orElseThrow(() -> new PostingNotFoundException(postingId));
        return PostingResponse.from(posting, false);
    }

    private LedgerAccount lockAccount(UUID accountId) {
        return ledgerAccountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    private void validateAccountActive(LedgerAccount account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Account is not active: " + account.getId());
        }
    }
}
