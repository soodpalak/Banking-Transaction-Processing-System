
package com.banking.repository;

import com.banking.entity.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
// Provides database operations for managing customer beneficiaries.
public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    // Retrieves beneficiaries linked to an account, ordered by newest first.
    List<Beneficiary> findByOwnerAccount_AccountIdOrderByCreatedAtDesc(
            Long ownerAccountId
    );

    boolean existsByOwnerAccount_AccountIdAndBeneficiaryAccount_AccountId(
            Long ownerAccountId,
            Long beneficiaryAccountId
    );

    Optional<Beneficiary> findByBeneficiaryIdAndOwnerAccount_AccountId(
            Long beneficiaryId,
            Long ownerAccountId
    );

    void deleteByBeneficiaryIdAndOwnerAccount_AccountId(
            Long beneficiaryId,
            Long ownerAccountId
    );
}

