package com.banking.controller;

import com.banking.dto.DashboardSummaryResponse;
import com.banking.dto.RecentTransactionResponse;
import com.banking.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public DashboardSummaryResponse getDashboardSummary() {
        return dashboardService.getDashboardSummary();
    }

    @GetMapping("/recent-transactions")
    public List<RecentTransactionResponse> getRecentTransactions() {
        return dashboardService.getRecentTransactions();
    }
}