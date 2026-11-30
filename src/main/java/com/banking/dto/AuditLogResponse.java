
package com.banking.dto;

import java.time.LocalDateTime;

public class AuditLogResponse {

    private Long auditId;
    private String transactionId;
    private String eventType;
    private LocalDateTime eventTimestamp;
    private String threadName;
    private Long durationMs;
    private String details;

    public AuditLogResponse(
            Long auditId,
            String transactionId,
            String eventType,
            LocalDateTime eventTimestamp,
            String threadName,
            Long durationMs,
            String details) {

        this.auditId = auditId;
        this.transactionId = transactionId;
        this.eventType = eventType;
        this.eventTimestamp = eventTimestamp;
        this.threadName = threadName;
        this.durationMs = durationMs;
        this.details = details;
    }

    public Long getAuditId() {
        return auditId;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getEventType() {
        return eventType;
    }

    public LocalDateTime getEventTimestamp() {
        return eventTimestamp;
    }

    public String getThreadName() {
        return threadName;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public String getDetails() {
        return details;
    }
}

