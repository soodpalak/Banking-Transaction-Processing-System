package com.banking.service;

import com.banking.entity.Customer;
import com.banking.exception.ResourceNotFoundException;
import com.banking.exception.TransactionPinException;
import com.banking.repository.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
// Handles transaction PIN verification and temporary PIN lock management.
@Service
public class TransactionPinService {
    // Defines the maximum number of incorrect transaction PIN attempts allowed.
    private static final int MAX_ATTEMPTS = 5;
    // Defines the duration of the temporary PIN lock after repeated incorrect attempts.
    private static final int LOCK_MINUTES = 15;

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    // Injects customer repository and password encoder for secure PIN verification.
    public TransactionPinService(
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder) {

        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            noRollbackFor = TransactionPinException.class
    )
    // Verifies the customer's transaction PIN and manages failed verification attempts.
    public void verifyPin(Long customerId, String pin) {
// Locks the customer record to prevent concurrent PIN verification attempts.
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found"
                ));

        if (customer.getTransactionPinHash() == null) {
            throw new TransactionPinException(
                    "Please set your transaction PIN first",
                    HttpStatus.CONFLICT
            );
        }


        LocalDateTime now = LocalDateTime.now();
// Checks whether the customer is currently under a temporary PIN lock.
        if (customer.getPinLockedUntil() != null) {

            if (customer.getPinLockedUntil().isAfter(now)) {
                throw new TransactionPinException(
                        "Transaction PIN is locked. Try again after "
                                + customer.getPinLockedUntil(),
                        HttpStatus.LOCKED
                );
            }
// Resets the expired PIN lock and failed attempt counter.
            customer.setPinLockedUntil(null);
            customer.setPinAttempts(0);
        }
// Validates the PIN format and compares it with the stored encrypted PIN.
        if (pin == null || !pin.matches("^[0-9]{4}$")
                || !passwordEncoder.matches(pin, customer.getTransactionPinHash())) {

            int attempts = customer.getPinAttempts() + 1;
            customer.setPinAttempts(attempts);
// Temporarily locks PIN verification after the maximum allowed failed attempts.
            if (attempts >= MAX_ATTEMPTS) {

                customer.setPinLockedUntil(
                        now.plusMinutes(LOCK_MINUTES)
                );

                throw new TransactionPinException(
                        "Maximum incorrect PIN attempts reached. "
                                + "Try again after 15 minutes",
                        HttpStatus.LOCKED
                );
            }

            throw new TransactionPinException(
                    "Incorrect transaction PIN. "
                            + (MAX_ATTEMPTS - attempts)
                            + " attempts remaining"
            );
        }
// Resets failed attempt tracking after successful PIN verification.
        customer.setPinAttempts(0);
        customer.setPinLockedUntil(null);

        customerRepository.save(customer);
    }
}
