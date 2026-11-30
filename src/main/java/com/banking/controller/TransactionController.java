package com.banking.controller;
import java.util.List;
import com.banking.dto.TransferRequest;
import com.banking.dto.DepositRequest;
import com.banking.dto.TransactionResponse;
import com.banking.dto.TransactionResult;
import com.banking.dto.WithdrawalRequest;
import com.banking.service.TransactionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransactionResponse> deposit(
            @Valid @RequestBody DepositRequest request) {

        TransactionResult result = transactionService.deposit(request);

        return ResponseEntity
                .status(result.isCreated()
                        ? HttpStatus.CREATED
                        : HttpStatus.OK)
                .body(result.getResponse());
    }

    @PostMapping("/withdraw")
    public ResponseEntity<TransactionResponse> withdraw(
            @Valid @RequestBody WithdrawalRequest request) {

        TransactionResult result = transactionService.withdraw(request);

        return ResponseEntity
                .status(result.isCreated()
                        ? HttpStatus.CREATED
                        : HttpStatus.OK)
                .body(result.getResponse());
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transfer(
            @Valid @RequestBody TransferRequest request) {

        TransactionResult result = transactionService.transfer(request);

        return ResponseEntity
                .status(result.isCreated()
                        ? HttpStatus.CREATED
                        : HttpStatus.OK)
                .body(result.getResponse());
    }
    @GetMapping
    public ResponseEntity<Page<TransactionResponse>> getSuccessfulTransactions(
            @RequestParam String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        Pageable pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(
                transactionService.getSuccessfulTransactions(type, pageable)
        );
    }
}