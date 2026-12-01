
package com.banking.dto;

public class AccountLookupResponse {

    private Long accountId;
    private String accountNumber;
    private String customerName;

    public AccountLookupResponse(
            Long accountId,
            String accountNumber,
            String customerName) {
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.customerName = customerName;
    }

    public Long getAccountId() {
        return accountId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getCustomerName() {
        return customerName;
    }
}
