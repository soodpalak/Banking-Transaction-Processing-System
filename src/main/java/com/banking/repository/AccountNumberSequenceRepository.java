
package com.banking.repository;

import com.banking.entity.AccountNumberSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AccountNumberSequenceRepository
        extends JpaRepository<AccountNumberSequence, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM AccountNumberSequence s WHERE s.sequenceName = :name")
    Optional<AccountNumberSequence> findByNameForUpdate(
            @Param("name") String name
    );
}
