
package com.banking.service;

import com.banking.dto.AccountRequest;
import com.banking.dto.AccountResponse;
import com.banking.dto.CustomerRequest;
import com.banking.dto.CustomerResponse;
import com.banking.entity.Account;
import com.banking.entity.Customer;
import com.banking.exception.DuplicateResourceException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.AccountRepository;
import com.banking.repository.CustomerRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;

import java.util.List;

@Service
public class CustomerService {

    private static final Logger logger =
            LoggerFactory.getLogger(CustomerService.class);

    private static final int ACTIVATION_CODE_VALIDITY_HOURS = 24;
    private static final int MAX_ACTIVATION_ATTEMPTS = 5;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    public CustomerService(
            CustomerRepository customerRepository,
            AccountService accountService,
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder) {

        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }


    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void verifyCustomerActivation(
            String accountNumber,
            String activationCode) {

        Account account = accountRepository
                .findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid account number or activation code"
                ));

        Long customerId = account.getCustomer().getCustomerId();

        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found"
                ));

        if (customer.getActivatedAt() != null
                || customer.getPasswordHash() != null) {
            throw new IllegalStateException(
                    "Customer account has already been activated"
            );
        }

        if (customer.getActivationAttempts() >= MAX_ACTIVATION_ATTEMPTS) {
            throw new IllegalStateException(
                    "Activation code is locked. Please contact the bank administrator."
            );
        }

        if (customer.getActivationCodeHash() == null
                || customer.getActivationCodeExpiresAt() == null
                || customer.getActivationCodeExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Invalid or expired activation code"
            );
        }

        if (!passwordEncoder.matches(
                activationCode,
                customer.getActivationCodeHash())) {

            customer.setActivationAttempts(
                    customer.getActivationAttempts() + 1
            );
            customerRepository.save(customer);

            int remainingAttempts =
                    MAX_ACTIVATION_ATTEMPTS - customer.getActivationAttempts();

            logger.warn(
                    "Customer activation verification failed: customerId={}, attempts={}",
                    customerId,
                    customer.getActivationAttempts()
            );

            throw new IllegalArgumentException(
                    remainingAttempts == 0
                            ? "Maximum attempts reached. Activation code is locked. Please contact the bank administrator."
                            : "Invalid activation code. " + remainingAttempts + " attempts remaining."
            );
        }

        logger.info(
                "Customer activation code verified successfully: customerId={}",
                customerId
        );
    }


    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public CustomerResponse activateCustomer(
            String accountNumber,
            String activationCode,
            String password) {

        logger.info("Customer activation attempt");

        Account account = accountRepository
                .findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid account number or activation code"
                ));

        Long customerId = account.getCustomer().getCustomerId();

        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found"
                ));

        if (customer.getActivatedAt() != null
                || customer.getPasswordHash() != null) {
            throw new IllegalStateException(
                    "Customer account has already been activated"
            );
        }
        if (customer.getActivationAttempts() >= MAX_ACTIVATION_ATTEMPTS) {
            throw new IllegalStateException(
                    "Activation code is locked. Please contact the bank administrator."
            );
        }

        if (customer.getActivationCodeHash() == null
                || customer.getActivationCodeExpiresAt() == null) {
            throw new IllegalArgumentException(
                    "Invalid or expired activation code"
            );
        }

        if (customer.getActivationCodeExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Invalid or expired activation code"
            );
        }

        if (!passwordEncoder.matches(
                activationCode,
                customer.getActivationCodeHash())) {

            customer.setActivationAttempts(
                    customer.getActivationAttempts() + 1
            );
            customerRepository.save(customer);

            int remainingAttempts =
                    MAX_ACTIVATION_ATTEMPTS - customer.getActivationAttempts();

            throw new IllegalArgumentException(
                    remainingAttempts == 0
                            ? "Maximum attempts reached. Activation code is locked."
                            : "Invalid activation code. " + remainingAttempts + " attempts remaining."
            );
        }

        customer.setPasswordHash(passwordEncoder.encode(password));
        customer.setActivationCodeHash(null);
        customer.setActivationCodeExpiresAt(null);
        customer.setActivatedAt(LocalDateTime.now());
        customer.setActivationAttempts(0);
        Customer activatedCustomer = customerRepository.save(customer);

        logger.info(
                "Customer activated successfully: customerId={}",
                customerId
        );

        return convertToResponse(activatedCustomer);
    }

    @Transactional(readOnly = true)
    public CustomerResponse customerLogin(
            String accountNumber,
            String password) {

        logger.info("Customer login attempt");

        Account account = accountRepository
                .findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid account number or password"
                ));

        Customer customer = account.getCustomer();
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new IllegalStateException(
                    "This account is inactive. Please contact the bank administrator."
            );
        }

        if (customer.getActivatedAt() == null
                || customer.getPasswordHash() == null) {
            throw new IllegalStateException(
                    "Customer account is not activated"
            );
        }

        if (!passwordEncoder.matches(password, customer.getPasswordHash())) {
            logger.warn("Customer login failed: invalid credentials");
            throw new IllegalArgumentException(
                    "Invalid account number or password"
            );
        }

        logger.info(
                "Customer login successful: customerId={}",
                customer.getCustomerId()
        );

        return convertToResponse(customer);
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {

        logger.info("Fetching all customers");

        List<CustomerResponse> customers = customerRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();

        logger.info("Successfully fetched {} customers", customers.size());

        return customers;
    }
    public Page<CustomerResponse> getCustomersPage(String search, Pageable pageable) {
        String searchValue = search == null ? "" : search.trim();

        Long customerId = null;

        if (!searchValue.isEmpty() && searchValue.matches("\\d+")) {
            try {
                customerId = Long.parseLong(searchValue);
            } catch (NumberFormatException ignored) {
            }
        }

        return customerRepository.searchCustomers(
                searchValue,
                customerId,
                pageable
        ).map(this::convertToResponse);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {

        logger.info("Fetching customer: customerId={}", id);

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Customer not found: customerId={}", id);
                    return new ResourceNotFoundException(
                            "Customer not found with ID: " + id);
                });

        logger.info("Customer fetched successfully: customerId={}", id);

        return convertToResponse(customer);
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {

        logger.info("Creating customer");

        if (customerRepository.findByEmail(request.getEmail()).isPresent()) {
            logger.warn("Customer creation rejected: duplicate email");
            throw new DuplicateResourceException("Email already exists");
        }

        if (customerRepository.findByPhone(request.getPhone()).isPresent()) {
            logger.warn("Customer creation rejected: duplicate phone");
            throw new DuplicateResourceException("Phone number already exists");
        }

        String rawActivationCode = generateActivationCode();

        Customer customer = new Customer();
        customer.setFullName(request.getFullName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());
        customer.setActivationCodeHash(
                passwordEncoder.encode(rawActivationCode)
        );
        customer.setActivationCodeExpiresAt(
                LocalDateTime.now().plusHours(ACTIVATION_CODE_VALIDITY_HOURS)
        );
        customer.setActivationAttempts(0);

        Customer savedCustomer = customerRepository.saveAndFlush(customer);
        entityManager.refresh(savedCustomer);

        AccountRequest accountRequest = new AccountRequest();
        accountRequest.setCustomerId(savedCustomer.getCustomerId());
        accountRequest.setBalance(BigDecimal.ZERO);
        accountRequest.setStatus("ACTIVE");

        AccountResponse accountResponse =
                accountService.createAccount(accountRequest);

        logger.info(
                "Customer and default account created successfully: customerId={}",
                savedCustomer.getCustomerId()
        );

        return new CustomerResponse(
                savedCustomer.getCustomerId(),
                savedCustomer.getFullName(),
                savedCustomer.getEmail(),
                savedCustomer.getPhone(),
                savedCustomer.getCreatedAt(),
                accountResponse.getAccountNumber(),
                rawActivationCode
        );
    }

    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {

        logger.info("Updating customer: customerId={}", id);

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Customer not found for update: customerId={}", id);
                    return new ResourceNotFoundException(
                            "Customer not found with ID: " + id);
                });

        customerRepository.findByEmail(request.getEmail())
                .filter(existing -> !existing.getCustomerId().equals(id))
                .ifPresent(existing -> {
                    logger.warn("Customer update rejected: duplicate email");
                    throw new DuplicateResourceException("Email already exists");
                });

        customerRepository.findByPhone(request.getPhone())
                .filter(existing -> !existing.getCustomerId().equals(id))
                .ifPresent(existing -> {
                    logger.warn("Customer update rejected: duplicate phone");
                    throw new DuplicateResourceException("Phone number already exists");
                });

        customer.setFullName(request.getFullName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());

        Customer updatedCustomer = customerRepository.save(customer);

        logger.info("Customer updated successfully: customerId={}", id);

        return convertToResponse(updatedCustomer);
    }

    @Transactional
    public void deleteCustomer(Long id) {

        logger.info("Deleting customer: customerId={}", id);

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Customer not found for deletion: customerId={}", id);
                    return new ResourceNotFoundException(
                            "Customer not found with ID: " + id);
                });

        customerRepository.delete(customer);

        logger.info("Customer deleted successfully: customerId={}", id);
    }

    private String generateActivationCode() {
        int code = SECURE_RANDOM.nextInt(1_000_000);
        return String.format("%06d", code);
    }


    @Transactional
    public CustomerResponse regenerateActivationCode(Long customerId) {

        logger.info("Regenerating activation code: customerId={}", customerId);

        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with ID: " + customerId
                ));

        if (customer.getActivatedAt() != null
                || customer.getPasswordHash() != null) {
            throw new IllegalStateException(
                    "Activated customer cannot receive a new activation code"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        boolean attemptsExhausted =
                customer.getActivationAttempts() >= MAX_ACTIVATION_ATTEMPTS;

        boolean codeExpired =
                customer.getActivationCodeHash() == null
                        || customer.getActivationCodeExpiresAt() == null
                        || !customer.getActivationCodeExpiresAt().isAfter(now);

        if (!attemptsExhausted && !codeExpired) {
            throw new IllegalStateException(
                    "Activation code is still valid. Regeneration is not allowed."
            );
        }

        Account account = accountRepository
                .findByCustomer_CustomerId(customerId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account found for this customer"
                ));

        String rawActivationCode = generateActivationCode();

        customer.setActivationCodeHash(
                passwordEncoder.encode(rawActivationCode)
        );

        customer.setActivationCodeExpiresAt(
                now.plusHours(ACTIVATION_CODE_VALIDITY_HOURS)
        );

        customer.setActivationAttempts(0);

        Customer updatedCustomer = customerRepository.save(customer);

        logger.info(
                "Activation code regenerated successfully: customerId={}",
                customerId
        );

        return new CustomerResponse(
                updatedCustomer.getCustomerId(),
                updatedCustomer.getFullName(),
                updatedCustomer.getEmail(),
                updatedCustomer.getPhone(),
                updatedCustomer.getCreatedAt(),
                account.getAccountNumber(),
                rawActivationCode,
                false
        );
    }



    @Transactional
    public void setTransactionPin(Long customerId, String pin) {

        logger.info("Setting transaction PIN: customerId={}", customerId);

        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with ID: " + customerId
                ));

        if (customer.getActivatedAt() == null
                || customer.getPasswordHash() == null) {
            throw new IllegalStateException(
                    "Customer account must be activated before setting transaction PIN"
            );
        }

        if (customer.getTransactionPinHash() != null) {
            throw new IllegalStateException(
                    "Transaction PIN has already been set"
            );
        }

        customer.setTransactionPinHash(passwordEncoder.encode(pin));
        customer.setPinAttempts(0);
        customer.setPinLockedUntil(null);
        customer.setPinSetAt(LocalDateTime.now());

        customerRepository.save(customer);

        logger.info("Transaction PIN set successfully: customerId={}", customerId);
    }



    private CustomerResponse convertToResponse(Customer customer) {

        LocalDateTime now = LocalDateTime.now();

        boolean isActivated =
                customer.getActivatedAt() != null
                        || customer.getPasswordHash() != null;

        boolean attemptsExhausted =
                customer.getActivationAttempts() >= MAX_ACTIVATION_ATTEMPTS;

        boolean codeExpired =
                customer.getActivationCodeHash() == null
                        || customer.getActivationCodeExpiresAt() == null
                        || !customer.getActivationCodeExpiresAt().isAfter(now);

        boolean canRegenerate =
                !isActivated && (attemptsExhausted || codeExpired);

        CustomerResponse response = new CustomerResponse(
                customer.getCustomerId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getCreatedAt(),
                null,
                null,
                canRegenerate
        );

        response.setHasTransactionPin(
                customer.getTransactionPinHash() != null
        );

        return response;
    }


}
