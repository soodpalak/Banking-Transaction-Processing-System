
package com.banking.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionResponse {

    private String transactionId;
    private String type;
    private BigDecimal amount;
    private String status;

    private Long sourceAccountId;
    private Long destinationAccountId;

    private String sourceAccountNumber;
    private String destinationAccountNumber;

    private String sourceCustomerName;
    private String destinationCustomerName;

    private LocalDateTime createdAt;

    public TransactionResponse(
            String transactionId,
            String type,
            BigDecimal amount,
            String status,
            Long sourceAccountId,
            Long destinationAccountId,
            LocalDateTime createdAt) {

        this.transactionId = transactionId;
        this.type = type;
        this.amount = amount;
        this.status = status;
        this.sourceAccountId = sourceAccountId;
        this.destinationAccountId = destinationAccountId;
        this.createdAt = createdAt;
    }

    public void setAccountDetails(
            String sourceAccountNumber,
            String destinationAccountNumber,
            String sourceCustomerName,
            String destinationCustomerName) {

        this.sourceAccountNumber = sourceAccountNumber;
        this.destinationAccountNumber = destinationAccountNumber;
        this.sourceCustomerName = sourceCustomerName;
        this.destinationCustomerName = destinationCustomerName;
    }

    public String getTransactionId() { return transactionId; }
    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }

    public Long getSourceAccountId() { return sourceAccountId; }
    public Long getDestinationAccountId() { return destinationAccountId; }

    public String getSourceAccountNumber() { return sourceAccountNumber; }
    public String getDestinationAccountNumber() { return destinationAccountNumber; }

    public String getSourceCustomerName() { return sourceCustomerName; }
    public String getDestinationCustomerName() { return destinationCustomerName; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}
