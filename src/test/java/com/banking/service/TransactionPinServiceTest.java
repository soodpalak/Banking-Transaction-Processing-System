
package com.banking.service;

import com.banking.entity.Customer;
import com.banking.exception.ResourceNotFoundException;
import com.banking.exception.TransactionPinException;
import com.banking.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionPinServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private TransactionPinService transactionPinService;

    private Customer customer;

    @BeforeEach
    void setUp() {
        customer = new Customer();
        customer.setCustomerId(1L);
        customer.setTransactionPinHash("encoded-pin");
        customer.setPinAttempts(0);
    }

    @Test
    void verifyPinShouldSucceedWithCorrectPin() {
        when(customerRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("1234", "encoded-pin"))
                .thenReturn(true);

        assertDoesNotThrow(() ->
                transactionPinService.verifyPin(1L, "1234"));

        assertEquals(0, customer.getPinAttempts());
        assertNull(customer.getPinLockedUntil());
        verify(customerRepository).save(customer);
    }

    @Test
    void verifyPinShouldRejectIncorrectPin() {
        when(customerRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("9999", "encoded-pin"))
                .thenReturn(false);

        assertThrows(TransactionPinException.class,
                () -> transactionPinService.verifyPin(1L, "9999"));

        assertEquals(1, customer.getPinAttempts());
        verify(customerRepository, never()).save(customer);
    }

    @Test
    void verifyPinShouldLockAfterFiveIncorrectAttempts() {
        customer.setPinAttempts(4);

        when(customerRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("9999", "encoded-pin"))
                .thenReturn(false);

        TransactionPinException exception = assertThrows(
                TransactionPinException.class,
                () -> transactionPinService.verifyPin(1L, "9999")
        );

        assertEquals(5, customer.getPinAttempts());
        assertNotNull(customer.getPinLockedUntil());
        assertTrue(customer.getPinLockedUntil().isAfter(LocalDateTime.now()));
        assertEquals(HttpStatus.LOCKED, exception.getStatus());
    }

    @Test
    void verifyPinShouldRejectWhenPinIsAlreadyLocked() {
        customer.setPinLockedUntil(LocalDateTime.now().plusMinutes(10));

        when(customerRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(customer));

        assertThrows(TransactionPinException.class,
                () -> transactionPinService.verifyPin(1L, "1234"));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void verifyPinShouldResetAttemptsAfterExpiredLock() {
        customer.setPinAttempts(5);
        customer.setPinLockedUntil(LocalDateTime.now().minusMinutes(1));

        when(customerRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("1234", "encoded-pin"))
                .thenReturn(true);

        assertDoesNotThrow(() ->
                transactionPinService.verifyPin(1L, "1234"));

        assertEquals(0, customer.getPinAttempts());
        assertNull(customer.getPinLockedUntil());
        verify(customerRepository).save(customer);
    }

    @Test
    void verifyPinShouldRejectWhenPinIsNotSet() {
        customer.setTransactionPinHash(null);

        when(customerRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(customer));

        assertThrows(TransactionPinException.class,
                () -> transactionPinService.verifyPin(1L, "1234"));

        verifyNoInteractions(passwordEncoder);
        verify(customerRepository, never()).save(customer);
    }

    @Test
    void verifyPinShouldThrowWhenCustomerDoesNotExist() {
        when(customerRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> transactionPinService.verifyPin(1L, "1234"));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void verifyPinShouldRejectInvalidPinFormat() {
        when(customerRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(customer));

        assertThrows(TransactionPinException.class,
                () -> transactionPinService.verifyPin(1L, "12AB"));

        assertEquals(1, customer.getPinAttempts());
        verifyNoInteractions(passwordEncoder);
    }
}
