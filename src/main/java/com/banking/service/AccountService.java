
package com.banking.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.banking.dto.AccountRequest;
import com.banking.dto.AccountResponse;
import com.banking.entity.Account;
import com.banking.entity.AccountNumberSequence;
import com.banking.entity.Customer;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.AccountRepository;
import com.banking.repository.CustomerRepository;
import com.banking.repository.AccountNumberSequenceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.banking.dto.AccountLookupResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Service
public class AccountService {

    private static final Logger logger =
            LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final AccountNumberSequenceRepository sequenceRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public AccountService(
            AccountRepository accountRepository,
            CustomerRepository customerRepository,
            AccountNumberSequenceRepository sequenceRepository) {

        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.sequenceRepository = sequenceRepository;
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAllAccounts() {

        logger.info("Fetching all accounts");

        List<AccountResponse> accounts = accountRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();

        logger.info("Successfully fetched {} accounts", accounts.size());

        return accounts;
    }
    @Transactional(readOnly = true)
    public Page<AccountResponse> getAccountsPage(String search, Pageable pageable) {

        String searchValue = search == null ? "" : search.trim();

        Long customerId = null;

        if (!searchValue.isEmpty() && searchValue.matches("\\d+")) {
            try {
                customerId = Long.parseLong(searchValue);
            } catch (NumberFormatException ignored) {
            }
        }

        return accountRepository.searchAccounts(
                searchValue,
                customerId,
                pageable
        ).map(this::convertToResponse);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountById(Long id) {

        logger.info("Fetching account: accountId={}", id);

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with ID: " + id));

        return convertToResponse(account);
    }

    @Transactional
    public AccountResponse updateAccountStatus(Long accountId, String status) {

        String updatedStatus = status == null ? "" : status.trim().toUpperCase();

        if (!updatedStatus.equals("ACTIVE") && !updatedStatus.equals("INACTIVE")) {
            throw new IllegalArgumentException("Status must be ACTIVE or INACTIVE");
        }

        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with ID: " + accountId
                ));

        String previousStatus = account.getStatus();

        account.setStatus(updatedStatus);

        Account updatedAccount = accountRepository.save(account);

        logger.info(
                "Account status updated: accountId={}, accountNumber={}, oldStatus={}, newStatus={}",
                accountId,
                account.getAccountNumber(),
                previousStatus,
                updatedStatus
        );

        return convertToResponse(updatedAccount);
    }


    @Transactional
    public AccountResponse createAccount(AccountRequest request) {

        logger.info("Creating account for customerId={}",
                request.getCustomerId());

        Customer customer = customerRepository.findById(
                        request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with ID: "
                                + request.getCustomerId()));

        // Lock sequence row to prevent duplicate account numbers
        AccountNumberSequence sequence = sequenceRepository
                .findByNameForUpdate("ACCOUNT")
                .orElseThrow(() -> new IllegalStateException(
                        "Account number sequence is not initialized"));

        // Generate next sequential account number
        long nextNumber = sequence.getLastNumber() + 1;

        sequence.setLastNumber(nextNumber);
        sequenceRepository.save(sequence);

        String generatedAccountNumber = "ACC" + nextNumber;

        Account account = new Account();

        account.setCustomer(customer);
        account.setAccountNumber(generatedAccountNumber);
        account.setBalance(request.getBalance());

        account.setStatus(
                request.getStatus() == null
                        || request.getStatus().isBlank()
                        ? "ACTIVE"
                        : request.getStatus()
        );

        Account savedAccount = accountRepository.saveAndFlush(account);
        entityManager.refresh(savedAccount);

        logger.info(
                "Account created successfully: accountId={}, accountNumber={}, customerId={}",
                savedAccount.getAccountId(),
                savedAccount.getAccountNumber(),
                customer.getCustomerId());

        return convertToResponse(savedAccount);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsByCustomerId(Long customerId) {

        logger.info("Fetching accounts for customerId={}", customerId);

        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException(
                    "Customer not found with ID: " + customerId);
        }

        List<AccountResponse> accounts =
                accountRepository.findByCustomer_CustomerId(customerId)
                        .stream()
                        .map(this::convertToResponse)
                        .toList();

        logger.info("Fetched {} accounts for customerId={}",
                accounts.size(), customerId);

        return accounts;
    }

    private AccountResponse convertToResponse(Account account) {

        return new AccountResponse(
                account.getAccountId(),
                account.getCustomer().getCustomerId(),
                account.getCustomer().getFullName(),
                account.getAccountNumber(),
                account.getBalance(),
                account.getStatus(),
                account.getCreatedAt()
        );
    }
    @Transactional(readOnly = true)
    public List<AccountLookupResponse> searchRecipientAccounts(String search) {

        String searchValue = search == null ? "" : search.trim();

        return accountRepository.searchActiveRecipientAccounts(
                        searchValue,
                        org.springframework.data.domain.PageRequest.of(0, 50)
                )
                .map(account -> new AccountLookupResponse(
                        account.getAccountId(),
                        account.getAccountNumber(),
                        account.getCustomer().getFullName()
                ))
                .toList();
    }
    @Transactional(readOnly = true)
    public AccountLookupResponse lookupAccountForCustomer(String accountNumber) {

        Account account = accountRepository.findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Recipient account not found"
                ));

        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new IllegalStateException("Recipient account is not active");
        }

        return new AccountLookupResponse(
                account.getAccountId(),
                account.getAccountNumber(),
                account.getCustomer().getFullName()
        );
    }
}
