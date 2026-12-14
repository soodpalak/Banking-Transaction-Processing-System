
package com.banking.repository;

import com.banking.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.List;
// Provides database operations for retrieving and managing bank accounts.
public interface AccountRepository extends JpaRepository<Account, Long> {
    // Acquires an exclusive lock to prevent concurrent modifications to an account.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountId = :accountId")
    Optional<Account> findByIdForUpdate(
            @Param("accountId") Long accountId);
    // Finds an account using its unique account number.
    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findByCustomer_CustomerId(Long customerId);
    long countByStatus(String status);

    Optional<Account> findByAccountNumberAndCustomer_FullNameIgnoreCase(
            String accountNumber,
            String fullName
    );
    Optional<Account> findByAccountIdAndCustomer_CustomerId(
            Long accountId,
            Long customerId
    );
    // Searches accounts by account number, customer name or customer ID with pagination.
    @Query("""
    SELECT a FROM Account a
    WHERE (
        :search = ''
        OR LOWER(a.accountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.customer.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR (:customerId IS NOT NULL AND a.customer.customerId = :customerId)
    )
    """)
    Page<Account> searchAccounts(
            @Param("search") String search,
            @Param("customerId") Long customerId,
            Pageable pageable
    );
    // Searches only active accounts that can be selected as transfer recipients.
    @Query("""
    SELECT a FROM Account a
    WHERE a.status = 'ACTIVE'
    AND (
        LOWER(a.accountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.customer.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    ORDER BY a.accountNumber
    """)
    Page<Account> searchActiveRecipientAccounts(
            @Param("search") String search,
            Pageable pageable
    );

}

