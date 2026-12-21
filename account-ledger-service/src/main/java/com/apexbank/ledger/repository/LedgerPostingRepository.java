package com.apexbank.ledger.repository;

import com.apexbank.ledger.domain.LedgerPosting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LedgerPostingRepository extends JpaRepository<LedgerPosting, UUID> {

    Optional<LedgerPosting> findByReferenceId(String referenceId);
}
