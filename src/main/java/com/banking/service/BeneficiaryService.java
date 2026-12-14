
package com.banking.service;

import com.banking.dto.AccountLookupResponse;
import com.banking.dto.BeneficiaryRequest;
import com.banking.dto.BeneficiaryResponse;
import com.banking.entity.Account;
import com.banking.entity.Beneficiary;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.AccountRepository;
import com.banking.repository.BeneficiaryRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
// Handles beneficiary verification, creation, retrieval and deletion operations.
@Service
public class BeneficiaryService {

    private static final String BANK_NAME = "FINORA BANK";

    private final BeneficiaryRepository beneficiaryRepository;
    private final AccountRepository accountRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public BeneficiaryService(
            BeneficiaryRepository beneficiaryRepository,
            AccountRepository accountRepository) {

        this.beneficiaryRepository = beneficiaryRepository;
        this.accountRepository = accountRepository;
    }
    // Validates account ownership and ensures the customer's account is active.
    private Account getOwnerAccount(Long ownerAccountId, Long customerId) {

        Account ownerAccount = accountRepository
                .findByAccountIdAndCustomer_CustomerId(
                        ownerAccountId,
                        customerId
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Your account was not found"
                ));

        if (!"ACTIVE".equalsIgnoreCase(ownerAccount.getStatus())) {
            throw new IllegalStateException(
                    "Your account is not active"
            );
        }

        return ownerAccount;
    }
    // Finds the beneficiary account and verifies that it is active.
    private Account getActiveBeneficiaryAccount(String accountNumber) {

        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Beneficiary account number is required"
            );
        }

        Account account = accountRepository
                .findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Beneficiary account not found"
                ));

        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new IllegalStateException(
                    "Beneficiary account is not active"
            );
        }

        return account;
    }
    // Verifies the recipient account and prevents adding the customer's own account.
    @Transactional(readOnly = true)
    public AccountLookupResponse verifyBeneficiary(
            Long ownerAccountId,
            String accountNumber,
            Long customerId) {

        Account ownerAccount = getOwnerAccount(
                ownerAccountId,
                customerId
        );

        Account beneficiaryAccount =
                getActiveBeneficiaryAccount(accountNumber);

        if (ownerAccount.getAccountId().equals(
                beneficiaryAccount.getAccountId())) {

            throw new IllegalArgumentException(
                    "You cannot add your own account as a beneficiary"
            );
        }

        return new AccountLookupResponse(
                beneficiaryAccount.getAccountId(),
                beneficiaryAccount.getAccountNumber(),
                beneficiaryAccount.getCustomer().getFullName()
        );
    }
    // Saves a beneficiary after validating ownership, account status and duplicate entries.
    @Transactional
    public BeneficiaryResponse addBeneficiary(
            Long ownerAccountId,
            BeneficiaryRequest request,
            Long customerId) {

        Account ownerAccount = getOwnerAccount(
                ownerAccountId,
                customerId
        );

        Account beneficiaryAccount =
                getActiveBeneficiaryAccount(request.getAccountNumber());

        if (ownerAccount.getAccountId().equals(
                beneficiaryAccount.getAccountId())) {

            throw new IllegalArgumentException(
                    "You cannot add your own account as a beneficiary"
            );
        }

        boolean alreadyExists = beneficiaryRepository
                .existsByOwnerAccount_AccountIdAndBeneficiaryAccount_AccountId(
                        ownerAccountId,
                        beneficiaryAccount.getAccountId()
                );

        if (alreadyExists) {
            throw new IllegalStateException(
                    "This beneficiary is already saved for this account"
            );
        }

        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setOwnerAccount(ownerAccount);
        beneficiary.setBeneficiaryAccount(beneficiaryAccount);

        Beneficiary savedBeneficiary =
                beneficiaryRepository.saveAndFlush(beneficiary);
        // Refreshes the saved entity to retrieve its latest database-generated values.
        entityManager.refresh(savedBeneficiary);

        return convertToResponse(savedBeneficiary);
    }
    // Retrieves all saved beneficiaries for the customer's account.
    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> getBeneficiaries(
            Long ownerAccountId,
            Long customerId) {

        getOwnerAccount(ownerAccountId, customerId);

        return beneficiaryRepository
                .findByOwnerAccount_AccountIdOrderByCreatedAtDesc(
                        ownerAccountId
                )
                .stream()
                .map(this::convertToResponse)
                .toList();
    }
    // Deletes a beneficiary after verifying that it belongs to the customer's account.
    @Transactional
    public void deleteBeneficiary(
            Long ownerAccountId,
            Long beneficiaryId,
            Long customerId) {

        getOwnerAccount(ownerAccountId, customerId);

        Beneficiary beneficiary = beneficiaryRepository
                .findByBeneficiaryIdAndOwnerAccount_AccountId(
                        beneficiaryId,
                        ownerAccountId
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Beneficiary not found for this account"
                ));

        beneficiaryRepository.delete(beneficiary);
    }
    // Converts a Beneficiary entity into a response DTO for the API.
    private BeneficiaryResponse convertToResponse(
            Beneficiary beneficiary) {

        Account account = beneficiary.getBeneficiaryAccount();

        return new BeneficiaryResponse(
                beneficiary.getBeneficiaryId(),
                account.getAccountId(),
                account.getAccountNumber(),
                account.getCustomer().getFullName(),
                BANK_NAME,
                beneficiary.getCreatedAt()
        );
    }
}
