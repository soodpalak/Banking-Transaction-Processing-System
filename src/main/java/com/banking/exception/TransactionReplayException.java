
package com.banking.exception;

public class TransactionReplayException extends RuntimeException {

    private final Integer httpStatus;

    public TransactionReplayException(Integer httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }
}

