
package com.banking.service;

import com.banking.dto.AccountTransactionCountResponse;
import com.banking.dto.CustomerTransactionHistoryResponse;
import com.banking.dto.DailyTransactionReportResponse;
import com.banking.dto.FailedReasonReportResponse;
import com.banking.dto.TopAccountReportResponse;
import com.banking.entity.Customer;
import com.banking.repository.CustomerRepository;
import com.banking.repository.ReportRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final ReportRepository reportRepository;
    private final CustomerRepository customerRepository;

    public ReportService(
            ReportRepository reportRepository,
            CustomerRepository customerRepository) {
        this.reportRepository = reportRepository;
        this.customerRepository = customerRepository;
    }

    // Report 1: Top 10 accounts by transaction volume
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

    // Report 2: Failed transactions grouped by reason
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

    // Report 3: Daily transaction amount by type
    public List<DailyTransactionReportResponse> getDailyTransactionReport() {

        return reportRepository.findDailyTransactionAmounts()
                .stream()
                .map(row -> new DailyTransactionReportResponse(
                        toLocalDate(row[0]),
                        (String) row[1],
                        toLong(row[2]),
                        toBigDecimal(row[3])
                ))
                .toList();
    }

    // Report 4: Accounts with more than N transactions
    public List<AccountTransactionCountResponse>
    getAccountsWithMoreThanNTransactions(long threshold) {

        if (threshold < 0) {
            throw new IllegalArgumentException(
                    "Transaction threshold cannot be negative"
            );
        }

        return reportRepository
                .findAccountsWithMoreThanNTransactions(threshold)
                .stream()
                .map(row -> new AccountTransactionCountResponse(
                        toLong(row[0]),
                        (String) row[1],
                        (String) row[2],
                        toLong(row[3])
                ))
                .toList();
    }

    // Report 5: Complete transaction history for a customer
    public List<CustomerTransactionHistoryResponse>
    getCustomerTransactionHistory(Long customerId) {

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer not found with ID: " + customerId
                ));

        return reportRepository
                .findCustomerTransactionHistory(customer.getCustomerId())
                .stream()
                .map(row -> new CustomerTransactionHistoryResponse(
                        (String) row[0],
                        (String) row[1],
                        toBigDecimal(row[2]),
                        (String) row[3],
                        (String) row[4],
                        (String) row[5],
                        toLocalDateTime(row[6])
                ))
                .toList();
    }

    // Safely convert SQL numeric values
    private Long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }

        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }

        return new BigDecimal(value.toString());
    }

    // Convert SQL DATE to LocalDate
    private LocalDate toLocalDate(Object value) {
        if (value instanceof Date) {
            return ((Date) value).toLocalDate();
        }

        if (value instanceof LocalDate) {
            return (LocalDate) value;
        }

        return LocalDate.parse(value.toString());
    }

    // Convert SQL TIMESTAMP to LocalDateTime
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

        return LocalDateTime.parse(value.toString().replace(" ", "T"));
    }
}
