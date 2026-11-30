
package com.banking.controller;

import com.banking.dto.AccountTransactionCountResponse;
import com.banking.dto.CustomerTransactionHistoryResponse;
import com.banking.dto.DailyTransactionReportResponse;
import com.banking.dto.FailedReasonReportResponse;
import com.banking.dto.TopAccountReportResponse;
import com.banking.service.ReportService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // Report 1: Top 10 accounts by transaction volume
    @GetMapping("/top-accounts")
    public List<TopAccountReportResponse> getTopAccounts() {
        return reportService.getTopAccounts();
    }

    // Report 2: Failed transactions grouped by reason
    @GetMapping("/failed-reasons")
    public List<FailedReasonReportResponse> getFailedReasonReport() {
        return reportService.getFailedReasonReport();
    }

    // Report 3: Daily transaction amount by type
    @GetMapping("/daily-transactions")
    public List<DailyTransactionReportResponse> getDailyTransactionReport() {
        return reportService.getDailyTransactionReport();
    }

    // Report 4: Accounts with more than N transactions
    @GetMapping("/accounts-above-threshold")
    public List<AccountTransactionCountResponse>
    getAccountsAboveThreshold(
            @RequestParam(defaultValue = "10") long threshold) {

        return reportService
                .getAccountsWithMoreThanNTransactions(threshold);
    }

    // Report 5: Complete transaction history for a customer
    @GetMapping("/customer/{customerId}/transactions")
    public List<CustomerTransactionHistoryResponse>
    getCustomerTransactionHistory(
            @PathVariable Long customerId) {

        return reportService.getCustomerTransactionHistory(customerId);
    }
}
