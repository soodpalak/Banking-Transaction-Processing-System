
package com.banking.service;

import com.banking.dto.FailedTransactionResponse;
import com.banking.entity.Account;
import com.banking.entity.BankTransaction;
import com.banking.entity.FailedTransaction;
import com.banking.repository.FailedTransactionRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
// Handles retrieval, summarization and conversion of failed transaction records.
@Service
public class FailedTransactionService {

    private final FailedTransactionRepository failedTransactionRepository;
    // Injects the repository used to access failed transaction records.
    public FailedTransactionService(FailedTransactionRepository failedTransactionRepository) {
        this.failedTransactionRepository = failedTransactionRepository;
    }
    // Retrieves failed transaction counts grouped by failure category.
    @Transactional(readOnly = true)
    public Map<String, Long> getFailureSummary() {
        Map<String, Long> summary = new LinkedHashMap<>();

        for (Object[] row : failedTransactionRepository.countFailedTransactionsByCategory()) {
            String category = (String) row[0];
            Long count = ((Number) row[1]).longValue();
            summary.put(category, count);
        }

        return summary;
    }
    // Retrieves failed transactions with category filtering, search and pagination.
    @Transactional(readOnly = true)
    public Page<FailedTransactionResponse> getFailedTransactions(
            String category,
            String search,
            Pageable pageable) {

        String categoryValue = category == null ? "" : category.trim();
        String searchValue = search == null ? "" : search.trim();

        return failedTransactionRepository
                .searchFailedTransactions(categoryValue, searchValue, pageable)
                .map(this::convertToResponse);
    }
    // Converts a FailedTransaction entity into a response DTO with account and customer details.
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

