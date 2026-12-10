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

// Handles REST API requests related to bank account management.
@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AccountService accountService;

    // Injects AccountService to delegate account-related business operations.
    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }


    // Retrieves all bank accounts for administrative use.
    @GetMapping
    public List<AccountResponse> getAllAccounts() {
        return accountService.getAllAccounts();
    }
    // Retrieves accounts in pages with optional search and sorting support.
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
    // Fetches a specific account using its unique account ID.
    @GetMapping("/{id}")
    public AccountResponse getAccountById(
            @PathVariable Long id) {
        return accountService.getAccountById(id);
    }
    // Updates the status of an existing bank account.
    @PutMapping("/{id}/status")
    public AccountResponse updateAccountStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        return accountService.updateAccountStatus(id, status);
    }

    // Validates the incoming account details and creates a new bank account.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(
            @Valid @RequestBody AccountRequest request) {
        return accountService.createAccount(request);
    }
    // Retrieves all accounts associated with a specific customer.
    @GetMapping("/customer/{customerId}")
    public List<AccountResponse> getAccountsByCustomerId(
            @PathVariable Long customerId) {
        return accountService.getAccountsByCustomerId(customerId);
    }
    // Retrieves accounts belonging to the currently authenticated customer.
    @GetMapping("/my-accounts")
    public List<AccountResponse> getMyAccounts(HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");
// Ensures that only logged-in customers can access their account details.
        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        return accountService.getAccountsByCustomerId(customerId);
    }
    // Searches recipient accounts using account number or customer name.
    @GetMapping("/search-recipients")
    public List<AccountLookupResponse> searchRecipientAccounts(
            @RequestParam(defaultValue = "") String search,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");
// Prevents unauthenticated users from searching recipient accounts.
        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        return accountService.searchRecipientAccounts(search);
    }
    // Verifies a recipient account number before allowing a money transfer.
    @GetMapping("/lookup/{accountNumber}")
    public AccountLookupResponse lookupAccount(
            @PathVariable String accountNumber,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");
// Ensures that recipient verification is available only to logged-in customers.
        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        return accountService.lookupAccountForCustomer(accountNumber);
    }
}
