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
import jakarta.servlet.http.HttpSession;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
// Handles API requests for deposits, withdrawals, transfers and transaction history.
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    // Injects TransactionService to process banking transactions.
    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }
    // Processes a deposit transaction.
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
    // Processes a withdrawal transaction.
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
    // Processes a fund transfer between two bank accounts.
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
    // Retrieves successful transactions with search and pagination support.
    @GetMapping
    public ResponseEntity<Page<TransactionResponse>> getSuccessfulTransactions(
            @RequestParam String type,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        Pageable pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(
                transactionService.getSuccessfulTransactions(
                        type, search.trim(), pageable
                )
        );
    }


    // CUSTOMER DEPOSIT
// Processes a deposit request for the authenticated customer.
    @PostMapping("/customer/deposit")
    public ResponseEntity<TransactionResponse> customerDeposit(
            @Valid @RequestBody DepositRequest request,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");
// Ensures that only authenticated customers can perform this operation.
        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        TransactionResult result =
                transactionService.depositForCustomer(request, customerId);

        return ResponseEntity.status(
                result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK
        ).body(result.getResponse());
    }

    // CUSTOMER WITHDRAWAL
// Processes a withdrawal request for the authenticated customer.
    @PostMapping("/customer/withdraw")
    public ResponseEntity<TransactionResponse> customerWithdraw(
            @Valid @RequestBody WithdrawalRequest request,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");
// Ensures that only authenticated customers can perform this operation.
        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        TransactionResult result =
                transactionService.withdrawForCustomer(request, customerId);

        return ResponseEntity.status(
                result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK
        ).body(result.getResponse());
    }

    // CUSTOMER TRANSFER
// Processes a fund transfer initiated by the authenticated customer.
    @PostMapping("/customer/transfer")
    public ResponseEntity<TransactionResponse> customerTransfer(
            @Valid @RequestBody TransferRequest request,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");
// Ensures that only authenticated customers can perform this operation.
        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        TransactionResult result =
                transactionService.transferForCustomer(request, customerId);

        return ResponseEntity.status(
                result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK
        ).body(result.getResponse());
    }

    // CUSTOMER TRANSACTION HISTORY
// Retrieves the authenticated customer's transaction history with pagination.
    @GetMapping("/customer/history")
    public ResponseEntity<Page<TransactionResponse>> getCustomerHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");

        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Invalid pagination values"
            );
        }
// Validates pagination values before retrieving transaction history.
        Pageable pageable = PageRequest.of(
                page,
                size,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC,
                        "createdAt"
                )
        );

        return ResponseEntity.ok(
                transactionService.getCustomerTransactions(
                        customerId, pageable
                )
        );
    }


}