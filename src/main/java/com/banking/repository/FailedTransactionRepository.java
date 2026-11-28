
package com.banking.repository;
import java.util.Optional;
import com.banking.entity.FailedTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FailedTransactionRepository
        extends JpaRepository<FailedTransaction, Long> {
    Optional<FailedTransaction> findByTransaction_TransactionId(
            String transactionId
    );
    List<FailedTransaction> findByErrorCategory(String errorCategory);
}

