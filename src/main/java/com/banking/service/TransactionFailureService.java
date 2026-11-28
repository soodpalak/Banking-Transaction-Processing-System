
package com.banking.service;

import com.banking.entity.Account;
import com.banking.entity.BankTransaction;
import com.banking.entity.FailedTransaction;
import com.banking.entity.TransactionAudit;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankTransactionRepository;
import com.banking.repository.FailedTransactionRepository;
import com.banking.repository.TransactionAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

        // Do not overwrite an existing transaction.
        if (bankTransactionRepository.existsById(transactionId)) {
            logger.info(
                    "Failed transaction recording skipped: transaction already exists, transactionId={}",
                    transactionId
            );
            return;
        }

        BankTransaction transaction = new BankTransaction();
        transaction.setTransactionId(transactionId);
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setStatus("FAILED");

        if (sourceAccountId != null) {
            Account source = accountRepository.getReferenceById(sourceAccountId);
            transaction.setSourceAccount(source);
        }

        if (destinationAccountId != null) {
            Account destination =
                    accountRepository.getReferenceById(destinationAccountId);
            transaction.setDestinationAccount(destination);
        }

        bankTransactionRepository.saveAndFlush(transaction);

        FailedTransaction failure = new FailedTransaction();
        failure.setTransaction(transaction);
        failure.setErrorCategory(
                errorCategory.substring(0, Math.min(errorCategory.length(), 50))
        );
        failure.setReason(
                reason.substring(0, Math.min(reason.length(), 500))
        );
        failure.setHttpStatus(httpStatus);
        failure.setResponseMessage(
                responseMessage.substring(0, Math.min(responseMessage.length(), 500))
        );

        failedTransactionRepository.save(failure);

        TransactionAudit audit = new TransactionAudit();
        audit.setTransaction(transaction);
        audit.setEventType("TRANSACTION_FAILED");
        audit.setThreadName(Thread.currentThread().getName());
        audit.setDurationMs(durationMs);
        audit.setDetails(
                "Category: " + errorCategory +
                        "; Reason: " + reason
        );

        transactionAuditRepository.save(audit);

        logger.info(
                "Failed transaction recorded successfully: transactionId={}, errorCategory={}, httpStatus={}, durationMs={}",
                transactionId,
                errorCategory,
                httpStatus,
                durationMs
        );
    }
}
