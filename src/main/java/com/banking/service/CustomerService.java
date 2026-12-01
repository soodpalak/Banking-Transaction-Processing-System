
package com.banking.service;

import com.banking.dto.CustomerRequest;
import com.banking.dto.CustomerResponse;
import com.banking.entity.Customer;
import com.banking.repository.CustomerRepository;
import com.banking.exception.DuplicateResourceException;
import com.banking.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.banking.dto.AccountRequest;
import com.banking.repository.AccountRepository;
import com.banking.entity.Account;
import java.math.BigDecimal;
import java.util.List;

@Service
public class CustomerService {

    private static final Logger logger =
            LoggerFactory.getLogger(CustomerService.class);

    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final AccountRepository accountRepository;
    @PersistenceContext
    private EntityManager entityManager;

    public CustomerService(
            CustomerRepository customerRepository,
            AccountService accountService,
            AccountRepository accountRepository) {

        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.accountRepository = accountRepository;
    }
    @Transactional(readOnly = true)
    public CustomerResponse customerLogin(String fullName, String accountNumber) {

        logger.info("Customer login attempt");

        Account account = accountRepository
                .findByAccountNumberAndCustomer_FullNameIgnoreCase(
                        accountNumber.trim(),
                        fullName.trim()
                )
                .orElseThrow(() -> {
                    logger.warn("Customer login failed: invalid details");
                    return new ResourceNotFoundException(
                            "Invalid customer name or account number"
                    );
                });

        logger.info(
                "Customer login successful: customerId={}",
                account.getCustomer().getCustomerId()
        );

        return convertToResponse(account.getCustomer());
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

        Customer customer = new Customer();
        customer.setFullName(request.getFullName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());

        Customer savedCustomer = customerRepository.saveAndFlush(customer);
        entityManager.refresh(savedCustomer);

        // Create default account with automatically generated account number
        AccountRequest accountRequest = new AccountRequest();
        accountRequest.setCustomerId(savedCustomer.getCustomerId());
        accountRequest.setBalance(BigDecimal.ZERO);
        accountRequest.setStatus("ACTIVE");

        accountService.createAccount(accountRequest);

        logger.info(
                "Customer and default account created successfully: customerId={}",
                savedCustomer.getCustomerId()
        );

        return convertToResponse(savedCustomer);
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

    private CustomerResponse convertToResponse(Customer customer) {

        return new CustomerResponse(
                customer.getCustomerId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getCreatedAt()
        );
    }
}
