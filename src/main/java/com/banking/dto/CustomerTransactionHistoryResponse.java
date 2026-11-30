
package com.banking.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CustomerTransactionHistoryResponse {

    private String transactionId;
    private String transactionType;
    private BigDecimal amount;
    private String status;
    private String sourceAccountNumber;
    private String destinationAccountNumber;
    private LocalDateTime createdAt;

    public CustomerTransactionHistoryResponse(
            String transactionId,
            String transactionType,
            BigDecimal amount,
            String status,
            String sourceAccountNumber,
            String destinationAccountNumber,
            LocalDateTime createdAt) {
        this.transactionId = transactionId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.status = status;
        this.sourceAccountNumber = sourceAccountNumber;
        this.destinationAccountNumber = destinationAccountNumber;
        this.createdAt = createdAt;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getStatus() {
        return status;
    }

    public String getSourceAccountNumber() {
        return sourceAccountNumber;
    }

    public String getDestinationAccountNumber() {
        return destinationAccountNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
