
package com.banking.controller;

import com.banking.dto.AccountLookupResponse;
import com.banking.dto.BeneficiaryRequest;
import com.banking.dto.BeneficiaryResponse;
import com.banking.service.BeneficiaryService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
// Handles API requests for managing customer beneficiaries.
@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(
            BeneficiaryService beneficiaryService) {

        this.beneficiaryService = beneficiaryService;
    }

    // Retrieves the logged-in customer's ID from the session.
    private Long getCustomerId(HttpSession session) {

        Long customerId =
                (Long) session.getAttribute("CUSTOMER_ID");
// Prevents unauthenticated users from accessing beneficiary operations.
        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        return customerId;
    }
    // Verifies the recipient account before adding or using it as a beneficiary.
    @GetMapping("/verify/{ownerAccountId}/{accountNumber}")
    public AccountLookupResponse verifyBeneficiary(
            @PathVariable Long ownerAccountId,
            @PathVariable String accountNumber,
            HttpSession session) {

        return beneficiaryService.verifyBeneficiary(
                ownerAccountId,
                accountNumber,
                getCustomerId(session)
        );
    }
    // Adds a verified beneficiary to the customer's selected account.
    @PostMapping("/{ownerAccountId}")
    @ResponseStatus(HttpStatus.CREATED)
    public BeneficiaryResponse addBeneficiary(
            @PathVariable Long ownerAccountId,
            @Valid @RequestBody BeneficiaryRequest request,
            HttpSession session) {

        return beneficiaryService.addBeneficiary(
                ownerAccountId,
                request,
                getCustomerId(session)
        );
    }
    // Retrieves the saved beneficiaries for a specific customer account.
    @GetMapping("/account/{ownerAccountId}")
    public List<BeneficiaryResponse> getBeneficiaries(
            @PathVariable Long ownerAccountId,
            HttpSession session) {

        return beneficiaryService.getBeneficiaries(
                ownerAccountId,
                getCustomerId(session)
        );
    }
    // Removes a saved beneficiary from the customer's account.
    @DeleteMapping("/{ownerAccountId}/{beneficiaryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBeneficiary(
            @PathVariable Long ownerAccountId,
            @PathVariable Long beneficiaryId,
            HttpSession session) {

        beneficiaryService.deleteBeneficiary(
                ownerAccountId,
                beneficiaryId,
                getCustomerId(session)
        );
    }
}

