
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

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/top-accounts")
    public List<TopAccountReportResponse> getTopAccounts() {
        return reportService.getTopAccounts();
    }

    @GetMapping("/failed-reasons")
    public List<FailedReasonReportResponse> getFailedReasonReport() {
        return reportService.getFailedReasonReport();
    }

    @GetMapping("/daily-transactions")
    public List<DailyTransactionReportResponse> getDailyTransactionReport() {
        return reportService.getDailyTransactionReport();
    }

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

    private int validateSize(int size) {
        if (size != 10 && size != 20 && size != 50) {
            throw new IllegalArgumentException(
                    "Page size must be 10, 20 or 50"
            );
        }

        return size;
    }
}
