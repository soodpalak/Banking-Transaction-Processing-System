
package com.banking.dto;

public class AccountTransactionCountResponse {

    private Long accountId;
    private String accountNumber;
    private String customerName;
    private Long transactionCount;

    public AccountTransactionCountResponse(
            Long accountId,
            String accountNumber,
            String customerName,
            Long transactionCount) {
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.customerName = customerName;
        this.transactionCount = transactionCount;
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

    public Long getTransactionCount() {
        return transactionCount;
    }
}
