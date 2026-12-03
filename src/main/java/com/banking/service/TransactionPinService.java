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

@Service
public class TransactionPinService {

    private static final int MAX_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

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
    public void verifyPin(Long customerId, String pin) {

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

        if (customer.getPinLockedUntil() != null) {

            if (customer.getPinLockedUntil().isAfter(now)) {
                throw new TransactionPinException(
                        "Transaction PIN is locked. Try again after "
                                + customer.getPinLockedUntil(),
                        HttpStatus.LOCKED
                );
            }

            customer.setPinLockedUntil(null);
            customer.setPinAttempts(0);
        }

        if (pin == null || !pin.matches("^[0-9]{4}$")
                || !passwordEncoder.matches(pin, customer.getTransactionPinHash())) {

            int attempts = customer.getPinAttempts() + 1;
            customer.setPinAttempts(attempts);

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

        customer.setPinAttempts(0);
        customer.setPinLockedUntil(null);

        customerRepository.save(customer);
    }
}
