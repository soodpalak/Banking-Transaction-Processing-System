
package com.banking.controller;

import com.banking.dto.AccountTransactionCountResponse;
import com.banking.dto.CustomerTransactionHistoryResponse;
import com.banking.dto.DailyTransactionReportResponse;
import com.banking.dto.FailedReasonReportResponse;
import com.banking.dto.TopAccountReportResponse;
import com.banking.service.ReportService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.List;
// Handles API requests for generating banking transaction reports.
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;
    // Injects ReportService to retrieve report data.
    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }
    // Retrieves accounts with the highest transaction activity.
    @GetMapping("/top-accounts")
    public List<TopAccountReportResponse> getTopAccounts() {
        return reportService.getTopAccounts();
    }
    // Retrieves failed transaction counts grouped by failure reason.
    @GetMapping("/failed-reasons")
    public List<FailedReasonReportResponse> getFailedReasonReport() {
        return reportService.getFailedReasonReport();
    }
    // Retrieves daily transaction statistics for reporting.
    @GetMapping("/daily-transactions")
    public List<DailyTransactionReportResponse> getDailyTransactionReport() {
        return reportService.getDailyTransactionReport();
    }
    // Retrieves daily transaction reports with pagination.
    @GetMapping("/daily-transactions/page")
    public Page<DailyTransactionReportResponse> getDailyTransactionReportPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(
                page,
                validateSize(size),
                Sort.unsorted()
        );

        return reportService.getDailyTransactionReportPage(pageable);
    }

    @GetMapping("/accounts-above-threshold")
    public List<AccountTransactionCountResponse> getAccountsAboveThreshold(
            @RequestParam(defaultValue = "10") long threshold) {

        return reportService.getAccountsWithMoreThanNTransactions(threshold);
    }
    // Retrieves paginated accounts having more transactions than the specified threshold.
    @GetMapping("/accounts-above-threshold/page")
    public Page<AccountTransactionCountResponse> getAccountsAboveThresholdPage(
            @RequestParam(defaultValue = "10") long threshold,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(
                page,
                validateSize(size),
                Sort.unsorted()
        );

        return reportService.getAccountsWithMoreThanNTransactionsPage(
                threshold,
                pageable
        );
    }
    // Retrieves a customer's transaction history filtered by transaction type.
    @GetMapping("/customer/{customerId}/transactions/page")
    public Page<CustomerTransactionHistoryResponse> getCustomerTransactionHistoryPage(
            @PathVariable Long customerId,
            @RequestParam String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(
                page,
                validateSize(size),
                Sort.unsorted()
        );

        return reportService.getCustomerTransactionHistoryPage(
                customerId,
                type,
                pageable
        );
    }
    // Restricts page size to the supported values of 10, 20 or 50.
    private int validateSize(int size) {
        if (size != 10 && size != 20 && size != 50) {
            throw new IllegalArgumentException(
                    "Page size must be 10, 20 or 50"
            );
        }

        return size;
    }
}
