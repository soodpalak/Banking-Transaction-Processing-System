
package com.banking.service;

import com.banking.dto.FailedTransactionResponse;
import com.banking.entity.Account;
import com.banking.entity.BankTransaction;
import com.banking.entity.FailedTransaction;
import com.banking.repository.FailedTransactionRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FailedTransactionService {

    private final FailedTransactionRepository failedTransactionRepository;

    public FailedTransactionService(FailedTransactionRepository failedTransactionRepository) {
        this.failedTransactionRepository = failedTransactionRepository;
    }

    @Transactional(readOnly = true)
    public Page<FailedTransactionResponse> getFailedTransactions(Pageable pageable) {

        return failedTransactionRepository.findAll(pageable)
                .map(this::convertToResponse);
    }

    private FailedTransactionResponse convertToResponse(FailedTransaction failed) {

        BankTransaction transaction = failed.getTransaction();

        Account source = transaction.getSourceAccount();
        Account destination = transaction.getDestinationAccount();

        String sourceAccountNumber =
                source == null ? null : source.getAccountNumber();

        String destinationAccountNumber =
                destination == null ? null : destination.getAccountNumber();

        String sourceCustomerName =
                source == null ? null : source.getCustomer().getFullName();

        String destinationCustomerName =
                destination == null ? null : destination.getCustomer().getFullName();

        return new FailedTransactionResponse(
                failed.getFailureId(),
                transaction.getTransactionId(),
                transaction.getType(),
                transaction.getAmount(),
                sourceAccountNumber,
                destinationAccountNumber,
                sourceCustomerName,
                destinationCustomerName,
                failed.getErrorCategory(),
                failed.getReason(),
                failed.getHttpStatus(),
                failed.getResponseMessage(),
                failed.getFailedAt()
        );
    }
}

