
package com.banking.service;

import com.banking.dto.DepositRequest;
import com.banking.dto.WithdrawalRequest;
import com.banking.dto.TransferRequest;
import com.banking.entity.Account;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankTransactionRepository;
import com.banking.repository.FailedTransactionRepository;
import com.banking.repository.TransactionAuditRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private BankTransactionRepository bankTransactionRepository;

    @Mock
    private FailedTransactionRepository failedTransactionRepository;

    @Mock
    private TransactionFailureService transactionFailureService;

    @Mock
    private TransactionAuditRepository transactionAuditRepository;

    @Mock
    private TransactionPinService transactionPinService;

    @InjectMocks
    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    void depositShouldIncreaseBalance() {

        Account account = createAccount(1L, "1000.00", "ACTIVE");

        when(bankTransactionRepository.findById("DEP-001"))
                .thenReturn(Optional.empty());

        when(accountRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(account));

        DepositRequest request = new DepositRequest();
        request.setTransactionId("DEP-001");
        request.setAccountId(1L);
        request.setAmount(new BigDecimal("250.00"));

        transactionService.deposit(request);

        assertEquals(new BigDecimal("1250.00"), account.getBalance());

        verify(accountRepository).save(account);
        verify(bankTransactionRepository).saveAndFlush(any());
        verify(transactionAuditRepository).save(any());
    }

    @Test
    void depositShouldRejectZeroAmount() {

        DepositRequest request = new DepositRequest();
        request.setTransactionId("DEP-002");
        request.setAccountId(1L);
        request.setAmount(BigDecimal.ZERO);

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(request));

        verifyNoInteractions(accountRepository);
        verify(bankTransactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void withdrawalShouldDecreaseBalance() {

        Account account = createAccount(2L, "1000.00", "ACTIVE");

        when(bankTransactionRepository.findById("WDR-001"))
                .thenReturn(Optional.empty());

        when(accountRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(account));

        WithdrawalRequest request = new WithdrawalRequest();
        request.setTransactionId("WDR-001");
        request.setAccountId(2L);
        request.setAmount(new BigDecimal("300.00"));

        transactionService.withdraw(request);

        assertEquals(new BigDecimal("700.00"), account.getBalance());

        verify(accountRepository).save(account);
        verify(bankTransactionRepository).saveAndFlush(any());
        verify(transactionAuditRepository).save(any());
    }

    @Test
    void withdrawalShouldRejectInsufficientBalance() {

        Account account = createAccount(3L, "100.00", "ACTIVE");

        when(bankTransactionRepository.findById("WDR-002"))
                .thenReturn(Optional.empty());

        when(accountRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(account));

        WithdrawalRequest request = new WithdrawalRequest();
        request.setTransactionId("WDR-002");
        request.setAccountId(3L);
        request.setAmount(new BigDecimal("150.00"));

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.withdraw(request));

        assertEquals(new BigDecimal("100.00"), account.getBalance());

        verify(accountRepository, never()).save(any());
        verify(bankTransactionRepository, never()).saveAndFlush(any());

        runRollbackCallbacks();

        verify(transactionFailureService).recordFailure(
                eq("WDR-002"),
                eq("WITHDRAWAL"),
                eq(new BigDecimal("150.00")),
                eq(3L),
                isNull(),
                eq("INSUFFICIENT_BALANCE"),
                anyString(),
                eq(400),
                eq("Insufficient balance"),
                anyLong()
        );
    }

    @Test
    void withdrawalShouldRejectInactiveAccount() {

        Account account = createAccount(4L, "500.00", "INACTIVE");

        when(bankTransactionRepository.findById("WDR-003"))
                .thenReturn(Optional.empty());

        when(accountRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(account));

        WithdrawalRequest request = new WithdrawalRequest();
        request.setTransactionId("WDR-003");
        request.setAccountId(4L);
        request.setAmount(new BigDecimal("50.00"));

        assertThrows(IllegalStateException.class,
                () -> transactionService.withdraw(request));

        assertEquals(new BigDecimal("500.00"), account.getBalance());

        verify(accountRepository, never()).save(any());
        verify(bankTransactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void transferShouldUpdateBothAccountBalances() {

        Account source = createAccount(5L, "1000.00", "ACTIVE");
        Account destination = createAccount(6L, "400.00", "ACTIVE");

        when(bankTransactionRepository.findById("TRF-001"))
                .thenReturn(Optional.empty());

        when(accountRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(source));

        when(accountRepository.findByIdForUpdate(6L))
                .thenReturn(Optional.of(destination));

        TransferRequest request = new TransferRequest();
        request.setTransactionId("TRF-001");
        request.setSourceAccountId(5L);
        request.setDestinationAccountId(6L);
        request.setAmount(new BigDecimal("250.00"));

        transactionService.transfer(request);

        assertEquals(new BigDecimal("750.00"), source.getBalance());
        assertEquals(new BigDecimal("650.00"), destination.getBalance());

        verify(accountRepository).save(source);
        verify(accountRepository).save(destination);
        verify(bankTransactionRepository).saveAndFlush(any());
        verify(transactionAuditRepository).save(any());
    }

    @Test
    void transferShouldRejectSameAccount() {

        TransferRequest request = new TransferRequest();
        request.setTransactionId("TRF-002");
        request.setSourceAccountId(7L);
        request.setDestinationAccountId(7L);
        request.setAmount(new BigDecimal("100.00"));

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(request));

        verify(accountRepository, never()).findByIdForUpdate(any());
        verify(bankTransactionRepository, never()).saveAndFlush(any());
    }

    private Account createAccount(Long id, String balance, String status) {

        Account account = new Account();
        account.setAccountId(id);
        account.setBalance(new BigDecimal(balance));
        account.setStatus(status);

        return account;
    }

    private void runRollbackCallbacks() {

        for (TransactionSynchronization synchronization :
                TransactionSynchronizationManager.getSynchronizations()) {

            synchronization.afterCompletion(
                    TransactionSynchronization.STATUS_ROLLED_BACK
            );
        }
    }
}
