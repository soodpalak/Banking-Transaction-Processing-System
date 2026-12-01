
package com.banking.repository;

import com.banking.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

}

