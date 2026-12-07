
package com.banking.service;

import com.banking.dto.DepositRequest;
import com.banking.dto.WithdrawalRequest;
import com.banking.dto.TransferRequest;
import com.banking.dto.TransactionResponse;
import com.banking.dto.TransactionResult;
import java.util.List;
import com.banking.entity.Account;
import com.banking.entity.BankTransaction;
import com.banking.entity.FailedTransaction;
import com.banking.entity.TransactionAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.banking.exception.DuplicateResourceException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.exception.TransactionReplayException;

import com.banking.repository.AccountRepository;
import com.banking.repository.BankTransactionRepository;
import com.banking.repository.FailedTransactionRepository;
import com.banking.repository.TransactionAuditRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Isolation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class TransactionService {

    private static final Logger logger =
            LoggerFactory.getLogger(TransactionService.class);

    private final AccountRepository accountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final FailedTransactionRepository failedTransactionRepository;
    private final TransactionFailureService transactionFailureService;
    private final TransactionAuditRepository transactionAuditRepository;
    private final TransactionPinService transactionPinService;
    public TransactionService(
            AccountRepository accountRepository,
            BankTransactionRepository bankTransactionRepository,
            FailedTransactionRepository failedTransactionRepository,
            TransactionFailureService transactionFailureService,
            TransactionAuditRepository transactionAuditRepository,
            TransactionPinService transactionPinService) {

        this.accountRepository = accountRepository;
        this.bankTransactionRepository = bankTransactionRepository;
        this.failedTransactionRepository = failedTransactionRepository;
        this.transactionFailureService = transactionFailureService;
        this.transactionAuditRepository = transactionAuditRepository;
        this.transactionPinService = transactionPinService;
    }

    private long calculateDuration(long startTimeNanos) {
        return (System.nanoTime() - startTimeNanos) / 1_000_000;
    }


    // COMMON IDEMPOTENCY CHECK


    private TransactionResult checkExistingTransaction(
            String transactionId,
            String type,
            BigDecimal amount,
            Long sourceAccountId,
            Long destinationAccountId) {

        var existingOptional =
                bankTransactionRepository.findById(transactionId);

        if (existingOptional.isEmpty()) {
            return null;
        }

        BankTransaction existing = existingOptional.get();

        Long existingSourceId =
                existing.getSourceAccount() == null
                        ? null
                        : existing.getSourceAccount().getAccountId();

        Long existingDestinationId =
                existing.getDestinationAccount() == null
                        ? null
                        : existing.getDestinationAccount().getAccountId();

        boolean sameRequest =
                type.equals(existing.getType())
                        && existing.getAmount() != null
                        && existing.getAmount().compareTo(amount) == 0
                        && Objects.equals(existingSourceId, sourceAccountId)
                        && Objects.equals(existingDestinationId, destinationAccountId);

        if (!sameRequest) {

            long startTimeNanos = System.nanoTime();

            logger.warn(
                    "Transaction ID reused with different details: transactionId={}",
                    transactionId
            );

            registerFailureAfterRollback(
                    transactionId,
                    type,
                    amount,
                    sourceAccountId,
                    destinationAccountId,
                    "DUPLICATE_TRANSACTION",
                    "Transaction ID was reused with different transaction details",
                    409,
                    "Transaction ID already exists with different details",
                    startTimeNanos
            );

            throw new DuplicateResourceException(
                    "Transaction ID already exists with different details"
            );
        }

        // Replay the original failure instead of executing again.
        if ("FAILED".equals(existing.getStatus())) {

            FailedTransaction failure =
                    failedTransactionRepository
                            .findByTransaction_TransactionId(transactionId)
                            .orElseThrow(() ->
                                    new DuplicateResourceException(
                                            "This transaction has already failed"
                                    )
                            );

            logger.info(
                    "Failed transaction replayed: transactionId={}, status={}",
                    transactionId,
                    failure.getHttpStatus()
            );

            throw new TransactionReplayException(
                    failure.getHttpStatus(),
                    failure.getResponseMessage()
            );
        }

        if (!"SUCCESS".equals(existing.getStatus())) {
            throw new DuplicateResourceException(
                    "Transaction is already being processed or has an unknown status"
            );
        }

        logger.info(
                "Successful transaction replayed: transactionId={}",
                transactionId
        );

        TransactionResponse response = new TransactionResponse(
                existing.getTransactionId(),
                existing.getType(),
                existing.getAmount(),
                existing.getStatus(),
                existingSourceId,
                existingDestinationId,
                existing.getCreatedAt() == null
                        ? LocalDateTime.now()
                        : existing.getCreatedAt()
        );

        return new TransactionResult(response, false);
    }


    // CUSTOMER ACCOUNT OWNERSHIP VALIDATION

    private void validateCustomerAccount(
            Long accountId,
            Long customerId,
            String transactionId,
            String type,
            BigDecimal amount,
            long startTimeNanos) {

        Account account = accountRepository.findById(accountId)
                .orElse(null);

        if (account == null) {
            registerFailureAfterRollback(
                    transactionId,
                    type,
                    amount,
                    "WITHDRAWAL".equals(type) || "TRANSFER".equals(type)
                            ? accountId : null,
                    "DEPOSIT".equals(type) ? accountId : null,
                    "ACCOUNT_NOT_FOUND",
                    "Account not found for " + type.toLowerCase(),
                    404,
                    "Account not found",
                    startTimeNanos
            );

            throw new ResourceNotFoundException("Account not found");
        }

        if (!account.getCustomer().getCustomerId().equals(customerId)) {
            throw new ResourceNotFoundException("Account not found");
        }
    }

    // CUSTOMER DEPOSIT

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResult depositForCustomer(
            DepositRequest request, Long customerId) {
        transactionPinService.verifyPin(customerId, request.getPin());
        validateCustomerAccount(
                request.getAccountId(),
                customerId,
                request.getTransactionId(),
                "DEPOSIT",
                request.getAmount(),
                System.nanoTime()
        );



        return deposit(request);
    }

    // CUSTOMER WITHDRAWAL

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResult withdrawForCustomer(
            WithdrawalRequest request, Long customerId) {
        transactionPinService.verifyPin(customerId, request.getPin());
        validateCustomerAccount(
                request.getAccountId(),
                customerId,
                request.getTransactionId(),
                "WITHDRAWAL",
                request.getAmount(),
                System.nanoTime()
        );



        return withdraw(request);
    }

    // CUSTOMER TRANSFER

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResult transferForCustomer(
            TransferRequest request, Long customerId) {
        transactionPinService.verifyPin(customerId, request.getPin());
        validateCustomerAccount(
                request.getSourceAccountId(),
                customerId,
                request.getTransactionId(),
                "TRANSFER",
                request.getAmount(),
                System.nanoTime()
        );



        return transfer(request);
    }


    // DEPOSIT

 //   @Transactional
 @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResult deposit(DepositRequest request) {

        long startTimeNanos = System.nanoTime();

        logger.info(
                "Deposit started: transactionId={}, accountId={}, amount={}",
                request.getTransactionId(),
                request.getAccountId(),
                request.getAmount()
        );

        if (request.getAmount() == null ||
                request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Deposit amount must be greater than zero"
            );
        }

        // Check before acquiring account lock.
        TransactionResult existingResult = checkExistingTransaction(
                request.getTransactionId(),
                "DEPOSIT",
                request.getAmount(),
                null,
                request.getAccountId()
        );

        if (existingResult != null) {
            return existingResult;
        }

        Account account = accountRepository
                .findByIdForUpdate(request.getAccountId())
                .orElseThrow(() -> {
                    logger.warn(
                            "Deposit rejected: account not found, transactionId={}, accountId={}",
                            request.getTransactionId(),
                            request.getAccountId()
                    );

                    registerFailureAfterRollback(
                            request.getTransactionId(),
                            "DEPOSIT",
                            request.getAmount(),
                            null,
                            request.getAccountId(),
                            "ACCOUNT_NOT_FOUND",
                            "Account not found for deposit",
                            404,
                            "Account not found",
                            startTimeNanos
                    );

                    return new ResourceNotFoundException("Account not found");
                });

        // Check again after acquiring the lock.
        existingResult = checkExistingTransaction(
                request.getTransactionId(),
                "DEPOSIT",
                request.getAmount(),
                null,
                request.getAccountId()
        );

        if (existingResult != null) {
            return existingResult;
        }

        if (!"ACTIVE".equals(account.getStatus())) {

            registerFailureAfterRollback(
                    request.getTransactionId(),
                    "DEPOSIT",
                    request.getAmount(),
                    null,
                    account.getAccountId(),
                    "ACCOUNT_INACTIVE",
                    "Deposit rejected because account is not active",
                    409,
                    "Account is not active",
                    startTimeNanos
            );

            throw new IllegalStateException("Account is not active");
        }

        BigDecimal updatedBalance =
                account.getBalance().add(request.getAmount());

        account.setBalance(updatedBalance);
        accountRepository.save(account);

        BankTransaction transaction = new BankTransaction();

        transaction.setTransactionId(request.getTransactionId());
        transaction.setType("DEPOSIT");
        transaction.setAmount(request.getAmount());
        transaction.setStatus("SUCCESS");
        transaction.setDestinationAccount(account);

        // Flush ensures duplicate IDs fail before the transaction commits.
        bankTransactionRepository.saveAndFlush(transaction);

        Long durationMs = calculateDuration(startTimeNanos);

        recordSuccessAudit(
                transaction,
                "DEPOSIT_SUCCESS",
                "Deposit completed successfully",
                durationMs
        );

        logger.info(
                "Deposit successful: transactionId={}, accountId={}, amount={}, durationMs={}",
                transaction.getTransactionId(),
                account.getAccountId(),
                transaction.getAmount(),
                durationMs
        );

        TransactionResponse response = new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getStatus(),
                null,
                account.getAccountId(),
                LocalDateTime.now()
        );

        return new TransactionResult(response, true);
    }

    // WITHDRAWAL

    // @Transactional
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResult withdraw(WithdrawalRequest request) {

        long startTimeNanos = System.nanoTime();

        logger.info(
                "Withdrawal started: transactionId={}, accountId={}, amount={}",
                request.getTransactionId(),
                request.getAccountId(),
                request.getAmount()
        );

        if (request.getAmount() == null ||
                request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Withdrawal amount must be greater than zero"
            );
        }

        TransactionResult existingResult = checkExistingTransaction(
                request.getTransactionId(),
                "WITHDRAWAL",
                request.getAmount(),
                request.getAccountId(),
                null
        );

        if (existingResult != null) {
            return existingResult;
        }

        Account account = accountRepository
                .findByIdForUpdate(request.getAccountId())
                .orElseThrow(() -> {
                    logger.warn(
                            "Withdrawal rejected: account not found, transactionId={}, accountId={}",
                            request.getTransactionId(),
                            request.getAccountId()
                    );

                    registerFailureAfterRollback(
                            request.getTransactionId(),
                            "WITHDRAWAL",
                            request.getAmount(),
                            request.getAccountId(),
                            null,
                            "ACCOUNT_NOT_FOUND",
                            "Account not found for withdrawal",
                            404,
                            "Account not found",
                            startTimeNanos
                    );

                    return new ResourceNotFoundException("Account not found");
                });

        existingResult = checkExistingTransaction(
                request.getTransactionId(),
                "WITHDRAWAL",
                request.getAmount(),
                request.getAccountId(),
                null
        );

        if (existingResult != null) {
            return existingResult;
        }

        if (!"ACTIVE".equals(account.getStatus())) {

            registerFailureAfterRollback(
                    request.getTransactionId(),
                    "WITHDRAWAL",
                    request.getAmount(),
                    account.getAccountId(),
                    null,
                    "ACCOUNT_INACTIVE",
                    "Withdrawal rejected because account is not active",
                    409,
                    "Account is not active",
                    startTimeNanos
            );

            throw new IllegalStateException("Account is not active");
        }

        if (account.getBalance().compareTo(request.getAmount()) < 0) {

            registerFailureAfterRollback(
                    request.getTransactionId(),
                    "WITHDRAWAL",
                    request.getAmount(),
                    account.getAccountId(),
                    null,
                    "INSUFFICIENT_BALANCE",
                    "Withdrawal rejected due to insufficient balance",
                    400,
                    "Insufficient balance",
                    startTimeNanos
            );

            throw new IllegalArgumentException("Insufficient balance");
        }

        BigDecimal updatedBalance =
                account.getBalance().subtract(request.getAmount());

        account.setBalance(updatedBalance);
        accountRepository.save(account);

        BankTransaction transaction = new BankTransaction();

        transaction.setTransactionId(request.getTransactionId());
        transaction.setType("WITHDRAWAL");
        transaction.setAmount(request.getAmount());
        transaction.setStatus("SUCCESS");
        transaction.setSourceAccount(account);

        bankTransactionRepository.saveAndFlush(transaction);

        Long durationMs = calculateDuration(startTimeNanos);

        recordSuccessAudit(
                transaction,
                "WITHDRAWAL_SUCCESS",
                "Withdrawal completed successfully",
                durationMs
        );

        logger.info(
                "Withdrawal successful: transactionId={}, accountId={}, amount={}, durationMs={}",
                transaction.getTransactionId(),
                account.getAccountId(),
                transaction.getAmount(),
                durationMs
        );

        TransactionResponse response = new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getStatus(),
                account.getAccountId(),
                null,
                LocalDateTime.now()
        );

        return new TransactionResult(response, true);
    }

    // TRANSFER

   // @Transactional
   @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResult transfer(TransferRequest request) {

        long startTimeNanos = System.nanoTime();

        logger.info(
                "Transfer request received: transactionId={}, sourceAccountId={}, destinationAccountId={}, amount={}",
                request.getTransactionId(),
                request.getSourceAccountId(),
                request.getDestinationAccountId(),
                request.getAmount()
        );

        if (request.getAmount() == null ||
                request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Transfer amount must be greater than zero"
            );
        }

       if (Objects.equals(
               request.getSourceAccountId(),
               request.getDestinationAccountId())) {

           registerFailureAfterRollback(
                   request.getTransactionId(),
                   "TRANSFER",
                   request.getAmount(),
                   request.getSourceAccountId(),
                   request.getDestinationAccountId(),
                   "INVALID_TRANSACTION",
                   "Transfer rejected because source and destination accounts are the same",
                   400,
                   "Source and destination accounts cannot be same",
                   startTimeNanos
           );

           throw new IllegalArgumentException(
                   "Source and destination accounts cannot be same"
           );
       }

        TransactionResult existingResult = checkExistingTransaction(
                request.getTransactionId(),
                "TRANSFER",
                request.getAmount(),
                request.getSourceAccountId(),
                request.getDestinationAccountId()
        );

        if (existingResult != null) {
            return existingResult;
        }

        Account sourceAccount;
        Account destinationAccount;

        // Lock accounts in ascending ID order to reduce deadlocks.
        if (request.getSourceAccountId() <
                request.getDestinationAccountId()) {

            sourceAccount = accountRepository
                    .findByIdForUpdate(request.getSourceAccountId())
                    .orElseThrow(() -> {
                        registerFailureAfterRollback(
                                request.getTransactionId(),
                                "TRANSFER",
                                request.getAmount(),
                                request.getSourceAccountId(),
                                request.getDestinationAccountId(),
                                "ACCOUNT_NOT_FOUND",
                                "Source account not found for transfer",
                                404,
                                "Source account not found",
                                startTimeNanos
                        );

                        return new ResourceNotFoundException(
                                "Source account not found"
                        );
                    });

            destinationAccount = accountRepository
                    .findByIdForUpdate(request.getDestinationAccountId())
                    .orElseThrow(() -> {
                        registerFailureAfterRollback(
                                request.getTransactionId(),
                                "TRANSFER",
                                request.getAmount(),
                                request.getSourceAccountId(),
                                request.getDestinationAccountId(),
                                "ACCOUNT_NOT_FOUND",
                                "Destination account not found for transfer",
                                404,
                                "Destination account not found",
                                startTimeNanos
                        );

                        return new ResourceNotFoundException(
                                "Destination account not found"
                        );
                    });

        } else {

            destinationAccount = accountRepository
                    .findByIdForUpdate(request.getDestinationAccountId())
                    .orElseThrow(() -> {
                        registerFailureAfterRollback(
                                request.getTransactionId(),
                                "TRANSFER",
                                request.getAmount(),
                                request.getSourceAccountId(),
                                request.getDestinationAccountId(),
                                "ACCOUNT_NOT_FOUND",
                                "Destination account not found for transfer",
                                404,
                                "Destination account not found",
                                startTimeNanos
                        );

                        return new ResourceNotFoundException(
                                "Destination account not found"
                        );
                    });

            sourceAccount = accountRepository
                    .findByIdForUpdate(request.getSourceAccountId())
                    .orElseThrow(() -> {
                        registerFailureAfterRollback(
                                request.getTransactionId(),
                                "TRANSFER",
                                request.getAmount(),
                                request.getSourceAccountId(),
                                request.getDestinationAccountId(),
                                "ACCOUNT_NOT_FOUND",
                                "Source account not found for transfer",
                                404,
                                "Source account not found",
                                startTimeNanos
                        );

                        return new ResourceNotFoundException(
                                "Source account not found"
                        );
                    });
        }

        // Check again after acquiring both locks.
        existingResult = checkExistingTransaction(
                request.getTransactionId(),
                "TRANSFER",
                request.getAmount(),
                request.getSourceAccountId(),
                request.getDestinationAccountId()
        );

        if (existingResult != null) {
            return existingResult;
        }

        if (!"ACTIVE".equals(sourceAccount.getStatus()) ||
                !"ACTIVE".equals(destinationAccount.getStatus())) {

            registerFailureAfterRollback(
                    request.getTransactionId(),
                    "TRANSFER",
                    request.getAmount(),
                    sourceAccount.getAccountId(),
                    destinationAccount.getAccountId(),
                    "ACCOUNT_INACTIVE",
                    "Transfer rejected because one or both accounts are inactive",
                    409,
                    "Both accounts must be active",
                    startTimeNanos
            );

            throw new IllegalStateException(
                    "Both accounts must be active"
            );
        }

        if (sourceAccount.getBalance().compareTo(
                request.getAmount()) < 0) {

            registerFailureAfterRollback(
                    request.getTransactionId(),
                    "TRANSFER",
                    request.getAmount(),
                    sourceAccount.getAccountId(),
                    destinationAccount.getAccountId(),
                    "INSUFFICIENT_BALANCE",
                    "Transfer rejected due to insufficient source account balance",
                    400,
                    "Insufficient balance",
                    startTimeNanos
            );

            throw new IllegalArgumentException("Insufficient balance");
        }

        BigDecimal updatedSourceBalance =
                sourceAccount.getBalance().subtract(request.getAmount());

        BigDecimal updatedDestinationBalance =
                destinationAccount.getBalance().add(request.getAmount());

        sourceAccount.setBalance(updatedSourceBalance);
        destinationAccount.setBalance(updatedDestinationBalance);

        accountRepository.save(sourceAccount);
        accountRepository.save(destinationAccount);

        BankTransaction transaction = new BankTransaction();

        transaction.setTransactionId(request.getTransactionId());
        transaction.setType("TRANSFER");
        transaction.setAmount(request.getAmount());
        transaction.setStatus("SUCCESS");
        transaction.setSourceAccount(sourceAccount);
        transaction.setDestinationAccount(destinationAccount);

        bankTransactionRepository.saveAndFlush(transaction);

        Long durationMs = calculateDuration(startTimeNanos);

        recordSuccessAudit(
                transaction,
                "TRANSFER_SUCCESS",
                "Transfer completed successfully",
                durationMs
        );

        logger.info(
                "Transfer successful: transactionId={}, sourceAccountId={}, destinationAccountId={}, amount={}, durationMs={}",
                transaction.getTransactionId(),
                sourceAccount.getAccountId(),
                destinationAccount.getAccountId(),
                transaction.getAmount(),
                durationMs
        );

        TransactionResponse response = new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getStatus(),
                sourceAccount.getAccountId(),
                destinationAccount.getAccountId(),
                LocalDateTime.now()
        );

        return new TransactionResult(response, true);
    }

    // REGISTER FAILURE AFTER ORIGINAL TRANSACTION ROLLBACK

    private void registerFailureAfterRollback(
            String transactionId,
            String type,
            BigDecimal amount,
            Long sourceAccountId,
            Long destinationAccountId,
            String errorCategory,
            String reason,
            Integer httpStatus,
            String responseMessage,
            long startTimeNanos) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {
                        logger.info(
                                "Transaction rollback callback triggered: transactionId={}, status={}",
                                transactionId,
                                status
                        );
                        if (status ==
                                TransactionSynchronization.STATUS_ROLLED_BACK) {

                            try {
                                transactionFailureService.recordFailure(
                                        transactionId,
                                        type,
                                        amount,
                                        sourceAccountId,
                                        destinationAccountId,
                                        errorCategory,
                                        reason,
                                        httpStatus,
                                        responseMessage,
                                        calculateDuration(startTimeNanos)
                                );

                            } catch (Exception exception) {

                                logger.error(
                                        "Could not record failed transaction: transactionId={}, errorCategory={}",
                                        transactionId,
                                        errorCategory,
                                        exception
                                );
                            }
                        }else {
                            logger.warn(
                                    "Failure callback skipped: transactionId={}, status={}",
                                    transactionId,
                                    status
                            );
                        }
                    }
                }
        );
    }

    // RECORD SUCCESS AUDIT

    private void recordSuccessAudit(
            BankTransaction transaction,
            String eventType,
            String details,
            Long durationMs) {

        TransactionAudit audit = new TransactionAudit();

        audit.setTransaction(transaction);
        audit.setEventType(eventType);
        audit.setThreadName(Thread.currentThread().getName());
        audit.setDurationMs(durationMs);
        audit.setDetails(details);

        transactionAuditRepository.save(audit);
    }

    // CUSTOMER TRANSACTION HISTORY

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getCustomerTransactions(
            Long customerId, Pageable pageable) {

        return bankTransactionRepository
                .findCustomerTransactions(customerId, pageable)
                .map(transaction -> {

                    Account source = transaction.getSourceAccount();
                    Account destination = transaction.getDestinationAccount();

                    TransactionResponse response = new TransactionResponse(
                            transaction.getTransactionId(),
                            transaction.getType(),
                            transaction.getAmount(),
                            transaction.getStatus(),
                            source == null ? null : source.getAccountId(),
                            destination == null ? null : destination.getAccountId(),
                            transaction.getCreatedAt()
                    );

                    response.setAccountDetails(
                            source == null ? null : source.getAccountNumber(),
                            destination == null ? null : destination.getAccountNumber(),
                            source == null ? null : source.getCustomer().getFullName(),
                            destination == null ? null : destination.getCustomer().getFullName()
                    );

                    return response;
                });
    }


    @Transactional(readOnly = true)
    public Page<TransactionResponse> getSuccessfulTransactions(
            String type, String search, Pageable pageable) {

        return bankTransactionRepository
                .searchSuccessfulTransactions(type, search, pageable)
                .map(transaction -> {
                    Account source = transaction.getSourceAccount();
                    Account destination = transaction.getDestinationAccount();

                    TransactionResponse response = new TransactionResponse(
                            transaction.getTransactionId(),
                            transaction.getType(),
                            transaction.getAmount(),
                            transaction.getStatus(),
                            source == null ? null : source.getAccountId(),
                            destination == null ? null : destination.getAccountId(),
                            transaction.getCreatedAt()
                    );

                    response.setAccountDetails(
                            source == null ? null : source.getAccountNumber(),
                            destination == null ? null : destination.getAccountNumber(),
                            source == null ? null : source.getCustomer().getFullName(),
                            destination == null ? null : destination.getCustomer().getFullName()
                    );

                    return response;
                });
    }

}
