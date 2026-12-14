
package com.banking.service;

import com.banking.dto.AccountTransactionCountResponse;
import com.banking.dto.CustomerTransactionHistoryResponse;
import com.banking.dto.DailyTransactionReportResponse;
import com.banking.dto.FailedReasonReportResponse;
import com.banking.dto.TopAccountReportResponse;
import com.banking.entity.Customer;
import com.banking.repository.CustomerRepository;
import com.banking.repository.ReportRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
// Handles report generation, data validation and conversion of query results into response DTOs.
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final ReportRepository reportRepository;
    private final CustomerRepository customerRepository;
    // Defines the transaction types allowed in customer transaction history reports.
    private static final Set<String> TRANSACTION_TYPES =
            Set.of("DEPOSIT", "WITHDRAWAL", "TRANSFER");
    // Injects repositories required to retrieve report and customer data.
    public ReportService(
            ReportRepository reportRepository,
            CustomerRepository customerRepository) {
        this.reportRepository = reportRepository;
        this.customerRepository = customerRepository;
    }
    // Retrieves the top 10 accounts based on successful transaction activity.
    public List<TopAccountReportResponse> getTopAccounts() {
        return reportRepository.findTop10AccountsByTransactionVolume()
                .stream()
                .map(row -> new TopAccountReportResponse(
                        toLong(row[0]),
                        (String) row[1],
                        (String) row[2],
                        toLong(row[3])
                ))
                .toList();
    }
    // Retrieves failed transaction statistics grouped by failure category.
    public List<FailedReasonReportResponse> getFailedReasonReport() {
        return reportRepository.findFailedTransactionsByReason()
                .stream()
                .map(row -> new FailedReasonReportResponse(
                        (String) row[0],
                        (String) row[1],
                        toLong(row[2])
                ))
                .toList();
    }
    // Retrieves daily transaction counts and amounts for reporting.
    public List<DailyTransactionReportResponse> getDailyTransactionReport() {
        return reportRepository.findDailyTransactionAmounts()
                .stream()
                .map(this::mapDailyTransaction)
                .toList();
    }
    // Retrieves daily transaction reports with pagination support.
    public Page<DailyTransactionReportResponse> getDailyTransactionReportPage(
            Pageable pageable) {
        return reportRepository.findDailyTransactionAmountsPage(pageable)
                .map(this::mapDailyTransaction);
    }
    // Retrieves accounts above the specified transaction threshold with pagination.
    public List<AccountTransactionCountResponse>
    getAccountsWithMoreThanNTransactions(long threshold) {

        if (threshold < 0) {
            throw new IllegalArgumentException(
                    "Transaction threshold cannot be negative"
            );
        }

        return reportRepository
                .findAccountsWithMoreThanNTransactions(
                        threshold,
                        Pageable.unpaged()
                )
                .map(this::mapAccountTransactionCount)
                .getContent();
    }
    // Retrieves accounts above the specified transaction threshold with pagination.
    public Page<AccountTransactionCountResponse>
    getAccountsWithMoreThanNTransactionsPage(
            long threshold,
            Pageable pageable) {

        validateThreshold(threshold);

        return reportRepository
                .findAccountsWithMoreThanNTransactions(threshold, pageable)
                .map(this::mapAccountTransactionCount);
    }


    // Retrieves a customer's transaction history after validating the customer and transaction type.
    public Page<CustomerTransactionHistoryResponse>
    getCustomerTransactionHistoryPage(
            Long customerId,
            String type,
            Pageable pageable) {

        Customer customer = findCustomer(customerId);

        String normalizedType = type == null
                ? ""
                : type.trim().toUpperCase();

        if (!TRANSACTION_TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException(
                    "Invalid transaction type. Use DEPOSIT, WITHDRAWAL or TRANSFER"
            );
        }

        return reportRepository.findCustomerTransactionHistoryPage(
                        customer.getCustomerId(),
                        normalizedType,
                        pageable
                )
                .map(this::mapCustomerTransaction);
    }
    // Finds a customer by ID or throws an exception if the customer does not exist.
    private Customer findCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer not found with ID: " + customerId
                ));
    }
    // Ensures that the transaction count threshold is not negative.
    private void validateThreshold(long threshold) {
        if (threshold < 0) {
            throw new IllegalArgumentException(
                    "Transaction threshold cannot be negative"
            );
        }
    }
    // Converts a daily transaction query result into a response DTO.
    private DailyTransactionReportResponse mapDailyTransaction(
            Object[] row) {

        return new DailyTransactionReportResponse(
                toLocalDate(row[0]),
                (String) row[1],
                toLong(row[2]),
                toBigDecimal(row[3])
        );
    }
    // Converts an account transaction count query result into a response DTO.
    private AccountTransactionCountResponse mapAccountTransactionCount(
            Object[] row) {

        return new AccountTransactionCountResponse(
                toLong(row[0]),
                (String) row[1],
                (String) row[2],
                toLong(row[3])
        );
    }
    // Converts a customer transaction history query result into a response DTO.
    private CustomerTransactionHistoryResponse mapCustomerTransaction(
            Object[] row) {

        return new CustomerTransactionHistoryResponse(
                (String) row[0],
                (String) row[1],
                toBigDecimal(row[2]),
                (String) row[3],
                (String) row[4],
                (String) row[5],
                toLocalDateTime(row[6])
        );
    }
    // Converts a query result into Long and handles null values.
    private Long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }
    // Converts a query result into BigDecimal while handling different numeric types.
    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }

        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }

        return new BigDecimal(value.toString());
    }
    // Converts supported date values into LocalDate.
    private LocalDate toLocalDate(Object value) {
        if (value instanceof Date) {
            return ((Date) value).toLocalDate();
        }

        if (value instanceof LocalDate) {
            return (LocalDate) value;
        }

        return LocalDate.parse(value.toString());
    }
    // Converts supported timestamp values into LocalDateTime.
    private LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof Timestamp) {
            return ((Timestamp) value).toLocalDateTime();
        }

        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }

        return LocalDateTime.parse(
                value.toString().replace(" ", "T")
        );
    }
}
