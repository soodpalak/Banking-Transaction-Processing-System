
package com.banking.exception;

import com.banking.dto.DepositRequest;
import com.banking.dto.WithdrawalRequest;
import com.banking.dto.TransferRequest;
import com.banking.entity.FailedTransaction;
import com.banking.service.TransactionFailureService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
// Handles application-wide exceptions and returns consistent API error responses.
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final TransactionFailureService transactionFailureService;

    // Injects the service responsible for recording failed transactions.
    public GlobalExceptionHandler(
            TransactionFailureService transactionFailureService) {
        this.transactionFailureService = transactionFailureService;
    }
    // Handles repeated transaction requests and returns the appropriate HTTP response.
    @ExceptionHandler(TransactionReplayException.class)
    public ResponseEntity<Map<String, Object>> handleTransactionReplay(
            TransactionReplayException exception) {

        Integer status = exception.getHttpStatus();
        HttpStatus httpStatus = HttpStatus.valueOf(status);

        logger.warn(
                "Failed transaction replayed: status={}, message={}",
                status,
                exception.getMessage()
        );

        Map<String, Object> response = Map.of(
                "timestamp", LocalDateTime.now(),
                "status", status,
                "error", httpStatus.getReasonPhrase(),
                "message", exception.getMessage()
        );

        return ResponseEntity.status(httpStatus).body(response);
    }
    // Handles transaction PIN verification errors.
    @ExceptionHandler(TransactionPinException.class)
    public ResponseEntity<Map<String, Object>> handleTransactionPin(
            TransactionPinException exception) {

        HttpStatus status = exception.getStatus();

        logger.warn(
                "Transaction PIN verification failed: status={}, message={}",
                status.value(),
                exception.getMessage()
        );

        Map<String, Object> response = Map.of(
                "timestamp", LocalDateTime.now(),
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", exception.getMessage()
        );

        return ResponseEntity.status(status).body(response);
    }
    // Handles conflicts caused by duplicate resources.
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateResource(
            DuplicateResourceException exception) {

        logger.warn("Duplicate resource error: {}", exception.getMessage());

        Map<String, Object> response = Map.of(
                "timestamp", LocalDateTime.now(),
                "status", 409,
                "error", "Conflict",
                "message", exception.getMessage()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
    // Collects request validation errors and returns them in a structured response.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException exception) {

        String validationMessage = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        logger.warn("Request validation failed: {}", validationMessage);

        recordInvalidAmountIfRequired(exception);

        Map<String, String> fieldErrors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage(),
                        (first, second) -> first,
                        LinkedHashMap::new
                ));

        Map<String, Object> response = Map.of(
                "timestamp", LocalDateTime.now(),
                "status", 400,
                "error", "Bad Request",
                "message", "Validation failed",
                "fieldErrors", fieldErrors
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
    // Records failed transaction attempts when the request contains an invalid amount.
    private void recordInvalidAmountIfRequired(
            MethodArgumentNotValidException exception) {

        boolean invalidAmount = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .anyMatch(error -> error.getField().equals("amount"));
// Skips failure recording when the validation error is unrelated to the amount field.
        if (!invalidAmount) {
            return;
        }

        Object target = exception.getBindingResult().getTarget();

        String transactionId = null;
        String type = null;
        BigDecimal amount = null;
        Long sourceAccountId = null;
        Long destinationAccountId = null;
// Extracts transaction details based on the type of request received.
        if (target instanceof DepositRequest request) {

            transactionId = request.getTransactionId();
            type = "DEPOSIT";
            amount = request.getAmount();
            destinationAccountId = request.getAccountId();
            logger.info(
                    "Invalid amount diagnostic: targetType={}, transactionId={}, accountId={}, amount={}",
                    target == null ? null : target.getClass().getSimpleName(),
                    transactionId,
                    destinationAccountId,
                    amount
            );
        } else if (target instanceof WithdrawalRequest request) {
            transactionId = request.getTransactionId();
            type = "WITHDRAWAL";
            amount = request.getAmount();
            sourceAccountId = request.getAccountId();

        } else if (target instanceof TransferRequest request) {
            transactionId = request.getTransactionId();
            type = "TRANSFER";
            amount = request.getAmount();
            sourceAccountId = request.getSourceAccountId();
            destinationAccountId = request.getDestinationAccountId();
        }
// Ensures sufficient transaction details are available before recording the failure.
        if (transactionId == null || transactionId.isBlank() || type == null) {
            logger.warn(
                    "Invalid amount failure could not be recorded because transaction details are missing"
            );
            return;
        }
// Removes invalid account IDs before saving the failed transaction.
        if (sourceAccountId != null && sourceAccountId <= 0) {
            sourceAccountId = null;
        }

        if (destinationAccountId != null && destinationAccountId <= 0) {
            destinationAccountId = null;
        }
// Determines the reason for the invalid amount failure.
        String reason = amount == null
                ? "Transaction amount is required"
                : "Transaction amount must be greater than zero";
// Saves the invalid amount attempt for administrative tracking.
        try {
            transactionFailureService.recordFailure(
                    transactionId,
                    type,
                    amount == null ? BigDecimal.ZERO : amount,
                    sourceAccountId,
                    destinationAccountId,
                    "INVALID_AMOUNT",
                    reason,
                    400,
                    reason,
                    0L
            );
            // Logs recording failures without interrupting the original validation response.
        } catch (Exception recordingException) {
            logger.error(
                    "Could not record invalid amount attempt: transactionId={}",
                    transactionId,
                    recordingException
            );
        }
    }
    // Handles requests for resources that do not exist.
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(
            ResourceNotFoundException exception) {

        logger.warn("Resource not found: {}", exception.getMessage());

        Map<String, Object> response = Map.of(
                "timestamp", LocalDateTime.now(),
                "status", 404,
                "error", "Not Found",
                "message", exception.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
    // Handles invalid arguments supplied to application methods
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(
            IllegalArgumentException exception) {

        logger.warn("Invalid argument: {}", exception.getMessage());

        Map<String, Object> response = Map.of(
                "timestamp", LocalDateTime.now(),
                "status", 400,
                "error", "Bad Request",
                "message", exception.getMessage()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
    // Handles operations that conflict with the current application state.
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalState(
            IllegalStateException exception) {

        logger.warn("Invalid application state: {}", exception.getMessage());

        Map<String, Object> response = Map.of(
                "timestamp", LocalDateTime.now(),
                "status", 409,
                "error", "Conflict",
                "message", exception.getMessage()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
    // Handles database constraint violations and integrity conflicts.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(
            DataIntegrityViolationException exception) {

        logger.error("Database integrity violation occurred", exception);

        Map<String, Object> response = Map.of(
                "timestamp", LocalDateTime.now(),
                "status", 409,
                "error", "Conflict",
                "message", "Transaction conflicts with an existing database record"
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
}
