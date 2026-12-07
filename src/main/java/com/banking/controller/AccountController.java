package com.banking.controller;

import com.banking.dto.AccountRequest;
import com.banking.dto.AccountResponse;
import com.banking.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import com.banking.dto.AccountLookupResponse;
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountResponse> getAllAccounts() {
        return accountService.getAllAccounts();
    }
    @GetMapping("/page")
    public Page<AccountResponse> getAccountsPage(
            @RequestParam(defaultValue = "") String search,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        return accountService.getAccountsPage(search, pageable);
    }
    @GetMapping("/{id}")
    public AccountResponse getAccountById(
            @PathVariable Long id) {
        return accountService.getAccountById(id);
    }

    @PutMapping("/{id}/status")
    public AccountResponse updateAccountStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        return accountService.updateAccountStatus(id, status);
    }


    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(
            @Valid @RequestBody AccountRequest request) {
        return accountService.createAccount(request);
    }

    @GetMapping("/customer/{customerId}")
    public List<AccountResponse> getAccountsByCustomerId(
            @PathVariable Long customerId) {
        return accountService.getAccountsByCustomerId(customerId);
    }
    @GetMapping("/my-accounts")
    public List<AccountResponse> getMyAccounts(HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");

        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        return accountService.getAccountsByCustomerId(customerId);
    }
    @GetMapping("/search-recipients")
    public List<AccountLookupResponse> searchRecipientAccounts(
            @RequestParam(defaultValue = "") String search,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");

        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        return accountService.searchRecipientAccounts(search);
    }
    @GetMapping("/lookup/{accountNumber}")
    public AccountLookupResponse lookupAccount(
            @PathVariable String accountNumber,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");

        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        return accountService.lookupAccountForCustomer(accountNumber);
    }
}
