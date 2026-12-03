
package com.banking.dto;

import java.time.LocalDateTime;

public class CustomerResponse {

    private Long customerId;
    private String fullName;
    private String email;
    private String phone;
    private LocalDateTime createdAt;
    private String accountNumber;
    private String activationCode;
    private boolean canRegenerateActivationCode;
    private boolean hasTransactionPin;
    public CustomerResponse() {
    }

    public CustomerResponse(
            Long customerId,
            String fullName,
            String email,
            String phone,
            LocalDateTime createdAt) {

        this(
                customerId,
                fullName,
                email,
                phone,
                createdAt,
                null,
                null,
                false
        );
    }

    public CustomerResponse(
            Long customerId,
            String fullName,
            String email,
            String phone,
            LocalDateTime createdAt,
            String accountNumber,
            String activationCode) {

        this(
                customerId,
                fullName,
                email,
                phone,
                createdAt,
                accountNumber,
                activationCode,
                false
        );
    }

    public CustomerResponse(
            Long customerId,
            String fullName,
            String email,
            String phone,
            LocalDateTime createdAt,
            String accountNumber,
            String activationCode,
            boolean canRegenerateActivationCode) {

        this.customerId = customerId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.createdAt = createdAt;
        this.accountNumber = accountNumber;
        this.activationCode = activationCode;
        this.canRegenerateActivationCode = canRegenerateActivationCode;
    }
    public boolean isHasTransactionPin() {
        return hasTransactionPin;
    }

    public void setHasTransactionPin(boolean hasTransactionPin) {
        this.hasTransactionPin = hasTransactionPin;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getActivationCode() {
        return activationCode;
    }

    public boolean isCanRegenerateActivationCode() {
        return canRegenerateActivationCode;
    }
}
