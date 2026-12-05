
package com.banking.controller;

import com.banking.dto.FailedTransactionResponse;
import com.banking.service.FailedTransactionService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
@RestController
@RequestMapping("/api/failed-transactions")
public class FailedTransactionController {

    private final FailedTransactionService failedTransactionService;

    public FailedTransactionController(
            FailedTransactionService failedTransactionService) {
        this.failedTransactionService = failedTransactionService;
    }

    @GetMapping
    public ResponseEntity<Page<FailedTransactionResponse>> getFailedTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "") String search) {

        if (page < 0 || size < 1 || size > 100) {
            return ResponseEntity.badRequest().build();
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "failedAt")
        );

        return ResponseEntity.ok(
                failedTransactionService.getFailedTransactions(
                        category, search, pageable
                )
        );
    }
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Long>> getFailureSummary() {
        return ResponseEntity.ok(failedTransactionService.getFailureSummary());
    }
}

