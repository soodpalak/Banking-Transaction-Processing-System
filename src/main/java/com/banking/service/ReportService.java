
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

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final ReportRepository reportRepository;
    private final CustomerRepository customerRepository;

    private static final Set<String> TRANSACTION_TYPES =
            Set.of("DEPOSIT", "WITHDRAWAL", "TRANSFER");

    public ReportService(
            ReportRepository reportRepository,
            CustomerRepository customerRepository) {
        this.reportRepository = reportRepository;
        this.customerRepository = customerRepository;
    }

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

    public List<DailyTransactionReportResponse> getDailyTransactionReport() {
        return reportRepository.findDailyTransactionAmounts()
                .stream()
                .map(this::mapDailyTransaction)
                .toList();
    }

    public Page<DailyTransactionReportResponse> getDailyTransactionReportPage(
            Pageable pageable) {

        return reportRepository.findDailyTransactionAmountsPage(pageable)
                .map(this::mapDailyTransaction);
    }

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

    public Page<AccountTransactionCountResponse>
    getAccountsWithMoreThanNTransactionsPage(
            long threshold,
            Pageable pageable) {

        validateThreshold(threshold);

        return reportRepository
                .findAccountsWithMoreThanNTransactions(threshold, pageable)
                .map(this::mapAccountTransactionCount);
    }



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

    private Customer findCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer not found with ID: " + customerId
                ));
    }

    private void validateThreshold(long threshold) {
        if (threshold < 0) {
            throw new IllegalArgumentException(
                    "Transaction threshold cannot be negative"
            );
        }
    }

    private DailyTransactionReportResponse mapDailyTransaction(
            Object[] row) {

        return new DailyTransactionReportResponse(
                toLocalDate(row[0]),
                (String) row[1],
                toLong(row[2]),
                toBigDecimal(row[3])
        );
    }

    private AccountTransactionCountResponse mapAccountTransactionCount(
            Object[] row) {

        return new AccountTransactionCountResponse(
                toLong(row[0]),
                (String) row[1],
                (String) row[2],
                toLong(row[3])
        );
    }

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

    private LocalDate toLocalDate(Object value) {
        if (value instanceof Date) {
            return ((Date) value).toLocalDate();
        }

        if (value instanceof LocalDate) {
            return (LocalDate) value;
        }

        return LocalDate.parse(value.toString());
    }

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
