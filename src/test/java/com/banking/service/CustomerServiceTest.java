
package com.banking.service;

import com.banking.dto.AccountResponse;
import com.banking.dto.CustomerRequest;
import com.banking.dto.CustomerResponse;
import com.banking.entity.Customer;
import com.banking.exception.DuplicateResourceException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.AccountRepository;
import com.banking.repository.CustomerRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private CustomerService customerService;

    private Customer customer;
    private CustomerRequest request;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                customerService, "entityManager", entityManager
        );

        customer = new Customer();
        customer.setCustomerId(1L);
        customer.setFullName("Test Customer");
        customer.setEmail("test@example.com");
        customer.setPhone("9876543210");

        request = new CustomerRequest();
        request.setFullName("Test Customer");
        request.setEmail("test@example.com");
        request.setPhone("9876543210");
    }

    @Test
    void getAllCustomersShouldReturnCustomerList() {
        when(customerRepository.findAll())
                .thenReturn(List.of(customer));

        List<CustomerResponse> result =
                customerService.getAllCustomers();

        assertEquals(1, result.size());
        assertEquals("Test Customer", result.get(0).getFullName());
        assertEquals("test@example.com", result.get(0).getEmail());
    }

    @Test
    void getCustomerByIdShouldReturnCustomer() {
        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        CustomerResponse result =
                customerService.getCustomerById(1L);

        assertEquals(1L, result.getCustomerId());
        assertEquals("Test Customer", result.getFullName());
    }

    @Test
    void getCustomerByIdShouldThrowWhenCustomerDoesNotExist() {
        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> customerService.getCustomerById(99L)
        );
    }

    @Test
    void createCustomerShouldCreateCustomerAndDefaultAccount() {
        when(customerRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.empty());

        when(customerRepository.findByPhone(request.getPhone()))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded-activation-code");

        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenAnswer(invocation -> {
                    Customer saved = invocation.getArgument(0);
                    saved.setCustomerId(10L);
                    return saved;
                });

        AccountResponse accountResponse = new AccountResponse(
                20L,
                10L,
                "Test Customer",
                "ACC1010",
                BigDecimal.ZERO,
                "ACTIVE",
                null
        );

        when(accountService.createAccount(any()))
                .thenReturn(accountResponse);

        CustomerResponse result =
                customerService.createCustomer(request);

        assertEquals(10L, result.getCustomerId());
        assertEquals("Test Customer", result.getFullName());
        assertEquals("test@example.com", result.getEmail());
        assertEquals("ACC1010", result.getAccountNumber());
        assertNotNull(result.getActivationCode());
        assertTrue(result.getActivationCode().matches("\\d{6}"));

        verify(customerRepository).saveAndFlush(any(Customer.class));
        verify(accountService).createAccount(any());
    }

    @Test
    void createCustomerShouldRejectDuplicateEmail() {
        when(customerRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(customer));

        assertThrows(
                DuplicateResourceException.class,
                () -> customerService.createCustomer(request)
        );

        verify(customerRepository, never())
                .saveAndFlush(any(Customer.class));
        verify(accountService, never()).createAccount(any());
    }

    @Test
    void createCustomerShouldRejectDuplicatePhone() {
        when(customerRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.empty());

        when(customerRepository.findByPhone(request.getPhone()))
                .thenReturn(Optional.of(customer));

        assertThrows(
                DuplicateResourceException.class,
                () -> customerService.createCustomer(request)
        );

        verify(customerRepository, never())
                .saveAndFlush(any(Customer.class));
        verify(accountService, never()).createAccount(any());
    }



    @Test
    void updateCustomerShouldUpdateCustomerDetails() {
        request.setFullName("Updated Customer");
        request.setEmail("updated@example.com");
        request.setPhone("9876543211");

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.findByEmail("updated@example.com"))
                .thenReturn(Optional.empty());

        when(customerRepository.findByPhone("9876543211"))
                .thenReturn(Optional.empty());

        when(customerRepository.save(customer))
                .thenReturn(customer);

        CustomerResponse result =
                customerService.updateCustomer(1L, request);

        assertEquals("Updated Customer", result.getFullName());
        assertEquals("updated@example.com", result.getEmail());
        assertEquals("9876543211", result.getPhone());

        verify(customerRepository).save(customer);
    }


    @Test
    void deleteCustomerShouldDeleteExistingCustomer() {
        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        assertDoesNotThrow(
                () -> customerService.deleteCustomer(1L)
        );

        verify(customerRepository).delete(customer);
    }
}
