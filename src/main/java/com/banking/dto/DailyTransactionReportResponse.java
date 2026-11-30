
package com.banking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DailyTransactionReportResponse {

    private LocalDate transactionDate;
    private String transactionType;
    private Long transactionCount;
    private BigDecimal totalAmount;

    public DailyTransactionReportResponse(
            LocalDate transactionDate,
            String transactionType,
            Long transactionCount,
            BigDecimal totalAmount) {
        this.transactionDate = transactionDate;
        this.transactionType = transactionType;
        this.transactionCount = transactionCount;
        this.totalAmount = totalAmount;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public Long getTransactionCount() {
        return transactionCount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
}
