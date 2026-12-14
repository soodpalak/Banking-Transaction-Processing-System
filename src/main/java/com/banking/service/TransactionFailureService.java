
package com.banking.service;

import com.banking.entity.Account;
import com.banking.entity.BankTransaction;
import com.banking.entity.FailedTransaction;
import com.banking.entity.TransactionAudit;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankTransactionRepository;
import com.banking.repository.FailedTransactionRepository;
import com.banking.repository.TransactionAuditRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
// Handles the recording of failed transactions and their audit records.
@Service
public class TransactionFailureService {
    // Provides logging for failed transaction recording and error tracking.
    private static final Logger logger =
            LoggerFactory.getLogger(TransactionFailureService.class);

    private final AccountRepository accountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final FailedTransactionRepository failedTransactionRepository;
    private final TransactionAuditRepository transactionAuditRepository;
    // Injects repositories required to save transaction, failure and audit records.
    public TransactionFailureService(
            AccountRepository accountRepository,
            BankTransactionRepository bankTransactionRepository,
            FailedTransactionRepository failedTransactionRepository,
            TransactionAuditRepository transactionAuditRepository) {

        this.accountRepository = accountRepository;
        this.bankTransactionRepository = bankTransactionRepository;
        this.failedTransactionRepository = failedTransactionRepository;
        this.transactionAuditRepository = transactionAuditRepository;
    }
    // Records a failed transaction independently of the original transaction.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(
            String transactionId,
            String type,
            BigDecimal amount,
            Long sourceAccountId,
            Long destinationAccountId,
            String errorCategory,
            String reason,
            Integer httpStatus,
            String responseMessage,
            Long durationMs) {

        logger.info(
                "Recording failed transaction: transactionId={}, type={}, errorCategory={}, httpStatus={}, durationMs={}",
                transactionId,
                type,
                errorCategory,
                httpStatus,
                durationMs
        );
// Skips failure recording when the transaction ID is missing.
        if (transactionId == null || transactionId.isBlank()) {
            logger.warn("Failure recording skipped because transaction ID is missing");
            return;
        }
// Prevents duplicate failure records for the same transaction ID.
        if (failedTransactionRepository
                .findByTransaction_TransactionId(transactionId)
                .isPresent()) {

            logger.warn(
                    "Failure record already exists for transactionId={}",
                    transactionId
            );
            return;
        }

        BankTransaction transaction =
                bankTransactionRepository.findById(transactionId).orElse(null);
// Checks whether a transaction record already exists in the database.
        boolean newFailedTransaction = transaction == null;
// Creates a failed transaction record when no existing record is found.
        if (newFailedTransaction) {
            transaction = new BankTransaction();
            transaction.setTransactionId(transactionId);
            transaction.setType(type);
            transaction.setAmount(amount);
            transaction.setStatus("FAILED");

            if (sourceAccountId != null &&
                    accountRepository.existsById(sourceAccountId)) {
                Account source = accountRepository.getReferenceById(sourceAccountId);
                transaction.setSourceAccount(source);
            }

            if (destinationAccountId != null &&
                    accountRepository.existsById(destinationAccountId)) {
                Account destination = accountRepository.getReferenceById(destinationAccountId);
                transaction.setDestinationAccount(destination);
            }

            transaction = bankTransactionRepository.saveAndFlush(transaction);
        }
// Creates a failure record containing attempted account details and error information.
        FailedTransaction failure = new FailedTransaction();
        failure.setAttemptedSourceAccountId(sourceAccountId);
        failure.setAttemptedDestinationAccountId(destinationAccountId);
        failure.setTransaction(transaction);
        failure.setErrorCategory(limit(errorCategory, 50, "UNKNOWN_ERROR"));
        failure.setReason(limit(reason, 500, "Transaction failed"));
        failure.setHttpStatus(httpStatus == null ? 400 : httpStatus);
        failure.setResponseMessage(
                limit(responseMessage, 500, "Transaction failed")
        );
        logger.info(
                "FailedTransaction before save: transactionId={}, attemptedSource={}, attemptedDestination={}",
                transactionId,
                failure.getAttemptedSourceAccountId(),
                failure.getAttemptedDestinationAccountId()
        );
        failedTransactionRepository.saveAndFlush(failure);

        if (newFailedTransaction) {
            // Creates an audit entry for the newly created failed transaction.
            TransactionAudit audit = new TransactionAudit();
            audit.setTransaction(transaction);
            audit.setEventType("TRANSACTION_FAILED");
            audit.setThreadName(Thread.currentThread().getName());
            audit.setDurationMs(durationMs);
            audit.setDetails(
                    "Category: " + limit(errorCategory, 200, "UNKNOWN_ERROR")
                            + "; Reason: " + limit(reason, 250, "Transaction failed")
            );

            transactionAuditRepository.save(audit);
        }

        logger.info(
                "Failed transaction recorded successfully: transactionId={}, errorCategory={}, httpStatus={}",
                transactionId,
                errorCategory,
                httpStatus
        );
    }
    // Applies default values and maximum length limits to stored text fields.
    private String limit(String value, int maxLength, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return value.substring(0, Math.min(value.length(), maxLength));
    }
}
