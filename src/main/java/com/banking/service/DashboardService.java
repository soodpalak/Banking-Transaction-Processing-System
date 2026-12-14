package com.banking.service;

import com.banking.dto.DashboardSummaryResponse;
import com.banking.repository.CustomerRepository;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankTransactionRepository;
import org.springframework.stereotype.Service;
import com.banking.dto.RecentTransactionResponse;
import com.banking.entity.BankTransaction;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
// Handles the retrieval and preparation of dashboard statistics and recent transactions.
@Service
public class DashboardService {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    // Injects repositories required to retrieve dashboard data.
    public DashboardService(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            BankTransactionRepository bankTransactionRepository) {

        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.bankTransactionRepository = bankTransactionRepository;
    }
    // Retrieves customer, account and transaction counts for the dashboard summary.
    public DashboardSummaryResponse getDashboardSummary() {

        long totalCustomers = customerRepository.count();

        long totalAccounts = accountRepository.count();

        long activeAccounts = accountRepository.countByStatus("ACTIVE");

        long successfulTransactions =
                bankTransactionRepository.countByStatus("SUCCESS");

        long failedTransactions =
                bankTransactionRepository.countByStatus("FAILED");

        return new DashboardSummaryResponse(
                totalCustomers,
                totalAccounts,
                activeAccounts,
                successfulTransactions,
                failedTransactions
        );
    }
    // Retrieves the 10 most recent transactions and converts them into response DTOs.
    @Transactional(readOnly = true)
    public List<RecentTransactionResponse> getRecentTransactions() {

        List<BankTransaction> transactions =
                bankTransactionRepository.findTop10ByOrderByCreatedAtDesc();

        return transactions.stream()
                .map(transaction -> new RecentTransactionResponse(
                        transaction.getTransactionId(),
                        transaction.getType(),
                        transaction.getAmount(),
                        transaction.getStatus(),

                        transaction.getSourceAccount() != null
                                ? transaction.getSourceAccount().getAccountNumber()
                                : null,

                        transaction.getDestinationAccount() != null
                                ? transaction.getDestinationAccount().getAccountNumber()
                                : null,

                        transaction.getCreatedAt()
                ))
                .toList();
    }
}
