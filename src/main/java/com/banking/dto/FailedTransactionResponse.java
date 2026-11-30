
package com.banking.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class FailedTransactionResponse {

    private Long failureId;
    private String transactionId;
    private String transactionType;
    private BigDecimal amount;

    private String sourceAccountNumber;
    private String destinationAccountNumber;

    private String sourceCustomerName;
    private String destinationCustomerName;

    private String errorCategory;
    private String reason;
    private Integer httpStatus;
    private String responseMessage;
    private LocalDateTime failedAt;

    public FailedTransactionResponse(
            Long failureId,
            String transactionId,
            String transactionType,
            BigDecimal amount,
            String sourceAccountNumber,
            String destinationAccountNumber,
            String sourceCustomerName,
            String destinationCustomerName,
            String errorCategory,
            String reason,
            Integer httpStatus,
            String responseMessage,
            LocalDateTime failedAt) {

        this.failureId = failureId;
        this.transactionId = transactionId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.sourceAccountNumber = sourceAccountNumber;
        this.destinationAccountNumber = destinationAccountNumber;
        this.sourceCustomerName = sourceCustomerName;
        this.destinationCustomerName = destinationCustomerName;
        this.errorCategory = errorCategory;
        this.reason = reason;
        this.httpStatus = httpStatus;
        this.responseMessage = responseMessage;
        this.failedAt = failedAt;
    }

    public Long getFailureId() { return failureId; }
    public String getTransactionId() { return transactionId; }
    public String getTransactionType() { return transactionType; }
    public BigDecimal getAmount() { return amount; }
    public String getSourceAccountNumber() { return sourceAccountNumber; }
    public String getDestinationAccountNumber() { return destinationAccountNumber; }
    public String getSourceCustomerName() { return sourceCustomerName; }
    public String getDestinationCustomerName() { return destinationCustomerName; }
    public String getErrorCategory() { return errorCategory; }
    public String getReason() { return reason; }
    public Integer getHttpStatus() { return httpStatus; }
    public String getResponseMessage() { return responseMessage; }
    public LocalDateTime getFailedAt() { return failedAt; }
}
