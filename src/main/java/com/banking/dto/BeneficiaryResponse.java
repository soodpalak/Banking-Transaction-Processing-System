
package com.banking.dto;

import java.time.LocalDateTime;
// Represents the beneficiary details returned in API responses.
public class BeneficiaryResponse {

    private Long beneficiaryId;
    private Long beneficiaryAccountId;
    private String accountNumber;
    private String beneficiaryName;
    private String bankName;
    private LocalDateTime createdAt;

    public BeneficiaryResponse(
            Long beneficiaryId,
            Long beneficiaryAccountId,
            String accountNumber,
            String beneficiaryName,
            String bankName,
            LocalDateTime createdAt) {

        this.beneficiaryId = beneficiaryId;
        this.beneficiaryAccountId = beneficiaryAccountId;
        this.accountNumber = accountNumber;
        this.beneficiaryName = beneficiaryName;
        this.bankName = bankName;
        this.createdAt = createdAt;
    }

    public Long getBeneficiaryId() {
        return beneficiaryId;
    }

    public Long getBeneficiaryAccountId() {
        return beneficiaryAccountId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getBeneficiaryName() {
        return beneficiaryName;
    }

    public String getBankName() {
        return bankName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}

