
package com.banking.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "FAILED_TRANSACTION")
public class FailedTransaction {
    @Column(name = "attempted_source_account_id")
    private Long attemptedSourceAccountId;

    @Column(name = "attempted_destination_account_id")
    private Long attemptedDestinationAccountId;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "failure_id")
    private Long failureId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false, unique = true)
    private BankTransaction transaction;

    @Column(name = "error_category", nullable = false, length = 50)
    private String errorCategory;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "http_status", nullable = false)
    private Integer httpStatus;

    @Column(name = "response_message", nullable = false, length = 500)
    private String responseMessage;

    @Column(name = "failed_at", insertable = false, updatable = false)
    private LocalDateTime failedAt;

    public FailedTransaction() {
    }
    public Long getAttemptedSourceAccountId() {
        return attemptedSourceAccountId;
    }

    public void setAttemptedSourceAccountId(Long attemptedSourceAccountId) {
        this.attemptedSourceAccountId = attemptedSourceAccountId;
    }

    public Long getAttemptedDestinationAccountId() {
        return attemptedDestinationAccountId;
    }

    public void setAttemptedDestinationAccountId(Long attemptedDestinationAccountId) {
        this.attemptedDestinationAccountId = attemptedDestinationAccountId;
    }

    public Long getFailureId() {
        return failureId;
    }

    public BankTransaction getTransaction() {
        return transaction;
    }

    public void setTransaction(BankTransaction transaction) {
        this.transaction = transaction;
    }

    public String getErrorCategory() {
        return errorCategory;
    }

    public void setErrorCategory(String errorCategory) {
        this.errorCategory = errorCategory;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public void setHttpStatus(Integer httpStatus) {
        this.httpStatus = httpStatus;
    }

    public String getResponseMessage() {
        return responseMessage;
    }

    public void setResponseMessage(String responseMessage) {
        this.responseMessage = responseMessage;
    }

    public LocalDateTime getFailedAt() {
        return failedAt;
    }
}
