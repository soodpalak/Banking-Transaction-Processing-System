
package com.banking.exception;

import org.springframework.http.HttpStatus;

public class TransactionPinException extends RuntimeException {

    private final HttpStatus status;

    public TransactionPinException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public TransactionPinException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}

