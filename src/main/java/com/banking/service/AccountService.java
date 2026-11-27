package com.banking.service;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.banking.dto.AccountRequest;
import com.banking.dto.AccountResponse;
import com.banking.entity.Account;
import com.banking.entity.Customer;
import com.banking.exception.DuplicateResourceException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.AccountRepository;
import com.banking.repository.CustomerRepository;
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
    @PersistenceContext
    private EntityManager entityManager;

    public AccountService(
            AccountRepository accountRepository,
            CustomerRepository customerRepository) {

        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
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
    public AccountResponse getAccountById(Long id) {

        logger.info("Fetching account: accountId={}", id);

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Account not found: accountId={}", id);
                    return new ResourceNotFoundException(
                            "Account not found with ID: " + id);
                });

        logger.info("Account fetched successfully: accountId={}", id);

        return convertToResponse(account);
    }

    @Transactional

    public AccountResponse createAccount(AccountRequest request) {

        logger.info("Creating account for customerId={}",
                request.getCustomerId());

        if (accountRepository.findByAccountNumber(
                request.getAccountNumber()).isPresent()) {

            logger.warn("Account creation rejected: duplicate account number");

            throw new DuplicateResourceException(
                    "Account number already exists");
        }

        Customer customer = customerRepository.findById(
                        request.getCustomerId())
                .orElseThrow(() -> {
                    logger.warn("Customer not found for account creation: customerId={}",
                            request.getCustomerId());

                    return new ResourceNotFoundException(
                            "Customer not found with ID: "
                                    + request.getCustomerId());
                });

        Account account = new Account();

        account.setCustomer(customer);
        account.setAccountNumber(request.getAccountNumber());
        account.setBalance(request.getBalance());
        account.setStatus(
                request.getStatus() == null
                        || request.getStatus().isBlank()
                        ? "ACTIVE"
                        : request.getStatus()
        );

        Account savedAccount = accountRepository.saveAndFlush(account);
        entityManager.refresh(savedAccount);

        logger.info("Account created successfully: accountId={}, customerId={}",
                savedAccount.getAccountId(),
                customer.getCustomerId());

        return convertToResponse(savedAccount);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsByCustomerId(Long customerId) {

        logger.info("Fetching accounts for customerId={}", customerId);

        if (!customerRepository.existsById(customerId)) {

            logger.warn("Customer not found while fetching accounts: customerId={}",
                    customerId);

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
                account.getAccountNumber(),
                account.getBalance(),
                account.getStatus(),
                account.getCreatedAt()
        );
    }

}
