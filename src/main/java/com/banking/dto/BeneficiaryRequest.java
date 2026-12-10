
package com.banking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
// Represents the request data required to add a beneficiary.
public class BeneficiaryRequest {
    // Ensures the beneficiary account number is provided and does not exceed the allowed length.
    @NotBlank(message = "Beneficiary account number is required")
    @Size(max = 20, message = "Account number cannot exceed 20 characters")
    private String accountNumber;

    public BeneficiaryRequest() {
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }
}

