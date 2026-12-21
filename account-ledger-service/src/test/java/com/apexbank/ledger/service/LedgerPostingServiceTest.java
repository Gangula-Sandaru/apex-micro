package com.apexbank.ledger.service;

import com.apexbank.ledger.domain.AccountStatus;
import com.apexbank.ledger.domain.AccountType;
import com.apexbank.ledger.domain.LedgerAccount;
import com.apexbank.ledger.domain.LedgerPosting;
import com.apexbank.ledger.domain.PostingStatus;
import com.apexbank.ledger.dto.CreatePostingRequest;
import com.apexbank.ledger.dto.PostingResponse;
import com.apexbank.ledger.exception.AccountNotFoundException;
import com.apexbank.ledger.exception.PostingNotFoundException;
import com.apexbank.ledger.repository.LedgerAccountRepository;
import com.apexbank.ledger.repository.LedgerPostingRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LedgerPostingServiceTest {

    @Mock
    private LedgerAccountRepository ledgerAccountRepository;

    @Mock
    private LedgerPostingRepository ledgerPostingRepository;

    @InjectMocks
    private LedgerPostingService ledgerPostingService;

    @Test
    void createPosting_validTransfer_updatesBalancesAndSavesPosting() {
        UUID debitId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID creditId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID postingId = UUID.randomUUID();

        LedgerAccount debitAccount = activeAccount(debitId, "LKR", new BigDecimal("5000.00"));
        LedgerAccount creditAccount = activeAccount(creditId, "LKR", new BigDecimal("1000.00"));

        when(ledgerPostingRepository.findByReferenceId("REF-001")).thenReturn(Optional.empty());
        when(ledgerAccountRepository.findByIdForUpdate(debitId)).thenReturn(Optional.of(debitAccount));
        when(ledgerAccountRepository.findByIdForUpdate(creditId)).thenReturn(Optional.of(creditAccount));
        when(ledgerPostingRepository.save(any(LedgerPosting.class))).thenAnswer(invocation -> {
            LedgerPosting saved = invocation.getArgument(0);
            saved.setId(postingId);
            saved.setPostedAt(Instant.now());
            return saved;
        });

        CreatePostingRequest request = new CreatePostingRequest(
                "REF-001",
                debitId,
                creditId,
                new BigDecimal("1500.00"),
                "lkr",
                "P2P transfer"
        );

        PostingResponse response = ledgerPostingService.createPosting(request);

        assertThat(response.postingId()).isEqualTo(postingId);
        assertThat(response.currency()).isEqualTo("LKR");
        assertThat(response.status()).isEqualTo(PostingStatus.POSTED);
        assertThat(response.idempotentReplay()).isFalse();
        assertThat(debitAccount.getBalance()).isEqualByComparingTo("3500.00");
        assertThat(creditAccount.getBalance()).isEqualByComparingTo("2500.00");
    }

    @Test
    void createPosting_duplicateReferenceId_returnsIdempotentReplay() {
        UUID postingId = UUID.randomUUID();
        UUID debitId = UUID.randomUUID();
        UUID creditId = UUID.randomUUID();

        LedgerPosting existing = LedgerPosting.builder()
                .id(postingId)
                .referenceId("REF-DUP")
                .debitAccountId(debitId)
                .creditAccountId(creditId)
                .amount(new BigDecimal("500.00"))
                .currency("LKR")
                .status(PostingStatus.POSTED)
                .postedAt(Instant.now())
                .build();

        when(ledgerPostingRepository.findByReferenceId("REF-DUP")).thenReturn(Optional.of(existing));

        CreatePostingRequest request = new CreatePostingRequest(
                "REF-DUP",
                debitId,
                creditId,
                new BigDecimal("500.00"),
                "LKR",
                "Retry"
        );

        PostingResponse response = ledgerPostingService.createPosting(request);

        assertThat(response.postingId()).isEqualTo(postingId);
        assertThat(response.idempotentReplay()).isTrue();
        verify(ledgerAccountRepository, never()).findByIdForUpdate(any());
        verify(ledgerPostingRepository, never()).save(any());
    }

    @Test
    void createPosting_insufficientBalance_throwsIllegalStateException() {
        UUID debitId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID creditId = UUID.fromString("00000000-0000-0000-0000-000000000002");

        LedgerAccount debitAccount = activeAccount(debitId, "LKR", new BigDecimal("100.00"));
        LedgerAccount creditAccount = activeAccount(creditId, "LKR", new BigDecimal("1000.00"));

        when(ledgerPostingRepository.findByReferenceId("REF-LOW")).thenReturn(Optional.empty());
        when(ledgerAccountRepository.findByIdForUpdate(debitId)).thenReturn(Optional.of(debitAccount));
        when(ledgerAccountRepository.findByIdForUpdate(creditId)).thenReturn(Optional.of(creditAccount));

        CreatePostingRequest request = new CreatePostingRequest(
                "REF-LOW",
                debitId,
                creditId,
                new BigDecimal("500.00"),
                "LKR",
                "Overdraw"
        );

        assertThatThrownBy(() -> ledgerPostingService.createPosting(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient balance");

        verify(ledgerAccountRepository, never()).save(any());
        verify(ledgerPostingRepository, never()).save(any());
    }

    @Test
    void createPosting_sameDebitAndCreditAccount_throwsIllegalArgumentException() {
        UUID accountId = UUID.randomUUID();
        when(ledgerPostingRepository.findByReferenceId("REF-SAME")).thenReturn(Optional.empty());

        CreatePostingRequest request = new CreatePostingRequest(
                "REF-SAME",
                accountId,
                accountId,
                new BigDecimal("100.00"),
                "LKR",
                "Self"
        );

        assertThatThrownBy(() -> ledgerPostingService.createPosting(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("different");
    }

    @Test
    void createPosting_missingAccount_throwsAccountNotFoundException() {
        UUID debitId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID creditId = UUID.fromString("00000000-0000-0000-0000-000000000002");

        when(ledgerPostingRepository.findByReferenceId("REF-MISS")).thenReturn(Optional.empty());
        when(ledgerAccountRepository.findByIdForUpdate(debitId)).thenReturn(Optional.empty());

        CreatePostingRequest request = new CreatePostingRequest(
                "REF-MISS",
                debitId,
                creditId,
                new BigDecimal("100.00"),
                "LKR",
                "Missing"
        );

        assertThatThrownBy(() -> ledgerPostingService.createPosting(request))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void getPosting_nonExistent_throwsPostingNotFoundException() {
        UUID postingId = UUID.randomUUID();
        when(ledgerPostingRepository.findById(postingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ledgerPostingService.getPosting(postingId))
                .isInstanceOf(PostingNotFoundException.class);
    }

    private LedgerAccount activeAccount(UUID id, String currency, BigDecimal balance) {
        return LedgerAccount.builder()
                .id(id)
                .customerId("CUST-001")
                .accountNumber("APX-" + id.toString().substring(0, 12))
                .accountType(AccountType.SAVINGS)
                .currency(currency)
                .balance(balance)
                .status(AccountStatus.ACTIVE)
                .build();
    }
}
