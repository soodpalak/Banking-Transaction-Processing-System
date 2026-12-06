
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

public interface AccountRepository extends JpaRepository<Account, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountId = :accountId")
    Optional<Account> findByIdForUpdate(
            @Param("accountId") Long accountId);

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

