
package com.banking.dto;

public class FailedReasonReportResponse {

    private String errorCategory;
    private String reason;
    private Long failureCount;

    public FailedReasonReportResponse(
            String errorCategory,
            String reason,
            Long failureCount) {
        this.errorCategory = errorCategory;
        this.reason = reason;
        this.failureCount = failureCount;
    }

    public String getErrorCategory() {
        return errorCategory;
    }

    public String getReason() {
        return reason;
    }

    public Long getFailureCount() {
        return failureCount;
    }
}

