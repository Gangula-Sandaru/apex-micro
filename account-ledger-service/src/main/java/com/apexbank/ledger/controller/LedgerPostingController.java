package com.apexbank.ledger.controller;

import com.apexbank.ledger.dto.CreatePostingRequest;
import com.apexbank.ledger.dto.PostingResponse;
import com.apexbank.ledger.service.LedgerPostingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger/postings")
@RequiredArgsConstructor
public class LedgerPostingController {

    private final LedgerPostingService ledgerPostingService;

    @PostMapping
    public ResponseEntity<PostingResponse> createPosting(
            @Valid @RequestBody CreatePostingRequest request
    ) {
        PostingResponse response = ledgerPostingService.createPosting(request);
        HttpStatus status = response.idempotentReplay() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/{postingId}")
    public ResponseEntity<PostingResponse> getPosting(@PathVariable UUID postingId) {
        return ResponseEntity.ok(ledgerPostingService.getPosting(postingId));
    }
}
