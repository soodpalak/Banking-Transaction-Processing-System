package com.banking.dto;

public class DashboardSummaryResponse {

    private long totalCustomers;
    private long totalAccounts;
    private long activeAccounts;
    private long successfulTransactions;
    private long failedTransactions;

    public DashboardSummaryResponse(
            long totalCustomers,
            long totalAccounts,
            long activeAccounts,
            long successfulTransactions,
            long failedTransactions) {

        this.totalCustomers = totalCustomers;
        this.totalAccounts = totalAccounts;
        this.activeAccounts = activeAccounts;
        this.successfulTransactions = successfulTransactions;
        this.failedTransactions = failedTransactions;
    }

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public long getTotalAccounts() {
        return totalAccounts;
    }

    public long getActiveAccounts() {
        return activeAccounts;
    }

    public long getSuccessfulTransactions() {
        return successfulTransactions;
    }

    public long getFailedTransactions() {
        return failedTransactions;
    }
}
