
package com.banking.service;

import com.banking.dto.AccountLookupResponse;
import com.banking.dto.AccountRequest;
import com.banking.dto.AccountResponse;
import com.banking.entity.Account;
import com.banking.entity.AccountNumberSequence;
import com.banking.entity.Customer;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.AccountRepository;
import com.banking.repository.AccountNumberSequenceRepository;
import com.banking.repository.CustomerRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountNumberSequenceRepository sequenceRepository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private AccountService accountService;

    private Customer customer;
    private Account account;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                accountService, "entityManager", entityManager
        );

        customer = new Customer();
        customer.setCustomerId(1L);
        customer.setFullName("Test Customer");

        account = new Account();
        account.setAccountId(10L);
        account.setCustomer(customer);
        account.setAccountNumber("ACC1001");
        account.setBalance(new BigDecimal("5000.00"));
        account.setStatus("ACTIVE");
    }

    @Test
    void getAllAccountsShouldReturnAccountList() {
        when(accountRepository.findAll())
                .thenReturn(List.of(account));

        List<AccountResponse> result =
                accountService.getAllAccounts();

        assertEquals(1, result.size());
        assertEquals("ACC1001", result.get(0).getAccountNumber());
        assertEquals("Test Customer", result.get(0).getCustomerName());
        verify(accountRepository).findAll();
    }

    @Test
    void getAccountByIdShouldReturnAccount() {
        when(accountRepository.findById(10L))
                .thenReturn(Optional.of(account));

        AccountResponse result =
                accountService.getAccountById(10L);

        assertEquals(10L, result.getAccountId());
        assertEquals("ACC1001", result.getAccountNumber());
        assertEquals(new BigDecimal("5000.00"), result.getBalance());
    }

    @Test
    void getAccountByIdShouldThrowWhenAccountDoesNotExist() {
        when(accountRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> accountService.getAccountById(99L));
    }

    @Test
    void createAccountShouldGenerateNextAccountNumber() {
        AccountRequest request = new AccountRequest();
        request.setCustomerId(1L);
        request.setBalance(new BigDecimal("1000.00"));
        request.setStatus("ACTIVE");

        AccountNumberSequence sequence =
                new AccountNumberSequence();
        sequence.setSequenceName("ACCOUNT");
        sequence.setLastNumber(1001L);

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(sequenceRepository.findByNameForUpdate("ACCOUNT"))
                .thenReturn(Optional.of(sequence));

        when(accountRepository.saveAndFlush(any(Account.class)))
                .thenAnswer(invocation -> {
                    Account saved = invocation.getArgument(0);
                    saved.setAccountId(11L);
                    return saved;
                });

        AccountResponse result =
                accountService.createAccount(request);

        assertEquals("ACC1002", result.getAccountNumber());
        assertEquals(new BigDecimal("1000.00"), result.getBalance());
        assertEquals("ACTIVE", result.getStatus());

        verify(sequenceRepository).save(sequence);
        verify(accountRepository).saveAndFlush(any(Account.class));
        verify(entityManager).refresh(any(Account.class));
    }

    @Test
    void createAccountShouldUseActiveStatusWhenStatusIsNull() {
        AccountRequest request = new AccountRequest();
        request.setCustomerId(1L);
        request.setBalance(new BigDecimal("500.00"));
        request.setStatus(null);

        AccountNumberSequence sequence =
                new AccountNumberSequence();
        sequence.setLastNumber(1001L);

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(sequenceRepository.findByNameForUpdate("ACCOUNT"))
                .thenReturn(Optional.of(sequence));

        when(accountRepository.saveAndFlush(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse result =
                accountService.createAccount(request);

        assertEquals("ACTIVE", result.getStatus());
    }

    @Test
    void createAccountShouldThrowWhenCustomerDoesNotExist() {
        AccountRequest request = new AccountRequest();
        request.setCustomerId(99L);
        request.setBalance(new BigDecimal("500.00"));

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> accountService.createAccount(request));

        verifyNoInteractions(sequenceRepository);
        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));
    }

    @Test
    void getAccountsByCustomerIdShouldReturnCustomerAccounts() {
        when(customerRepository.existsById(1L))
                .thenReturn(true);

        when(accountRepository.findByCustomer_CustomerId(1L))
                .thenReturn(List.of(account));

        List<AccountResponse> result =
                accountService.getAccountsByCustomerId(1L);

        assertEquals(1, result.size());
        assertEquals("ACC1001", result.get(0).getAccountNumber());
    }

    @Test
    void lookupAccountShouldReturnActiveRecipient() {
        when(accountRepository.findByAccountNumber("ACC1001"))
                .thenReturn(Optional.of(account));

        AccountLookupResponse result =
                accountService.lookupAccountForCustomer(" ACC1001 ");

        assertEquals(10L, result.getAccountId());
        assertEquals("ACC1001", result.getAccountNumber());
        assertEquals("Test Customer", result.getCustomerName());
    }
}
