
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

@Service
public class TransactionFailureService {

    private static final Logger logger =
            LoggerFactory.getLogger(TransactionFailureService.class);

    private final AccountRepository accountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final FailedTransactionRepository failedTransactionRepository;
    private final TransactionAuditRepository transactionAuditRepository;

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

        if (transactionId == null || transactionId.isBlank()) {
            logger.warn("Failure recording skipped because transaction ID is missing");
            return;
        }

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

        boolean newFailedTransaction = transaction == null;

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

    private String limit(String value, int maxLength, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return value.substring(0, Math.min(value.length(), maxLength));
    }
}
