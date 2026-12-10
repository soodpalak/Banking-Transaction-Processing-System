package com.banking.controller;

import com.banking.dto.DashboardSummaryResponse;
import com.banking.dto.RecentTransactionResponse;
import com.banking.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
// Handles API requests for dashboard information.
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    // Injects DashboardService to retrieve dashboard data.
    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }
    // Retrieves the summary of banking activities for the dashboard.
    @GetMapping("/summary")
    public DashboardSummaryResponse getDashboardSummary() {
        return dashboardService.getDashboardSummary();
    }
    // Retrieves recent transactions for display on the dashboard.
    @GetMapping("/recent-transactions")
    public List<RecentTransactionResponse> getRecentTransactions() {
        return dashboardService.getRecentTransactions();
    }
}