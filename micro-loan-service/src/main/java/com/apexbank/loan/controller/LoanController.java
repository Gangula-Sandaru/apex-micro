package com.apexbank.loan.controller;

import com.apexbank.loan.dto.LoanApplicationRequest;
import com.apexbank.loan.dto.LoanApplicationResponse;
import com.apexbank.loan.service.LoanEvaluationService;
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
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanEvaluationService loanEvaluationService;

    @PostMapping("/apply")
    public ResponseEntity<LoanApplicationResponse> applyForLoan(
            @Valid @RequestBody LoanApplicationRequest request
    ) {
        LoanApplicationResponse response = loanEvaluationService.applyForLoan(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{loanId}")
    public ResponseEntity<LoanApplicationResponse> getLoanStatus(@PathVariable UUID loanId) {
        return ResponseEntity.ok(loanEvaluationService.getLoanStatus(loanId));
    }
}
