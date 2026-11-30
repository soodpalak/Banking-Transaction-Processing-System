
package com.banking.repository;

import com.banking.entity.FailedTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FailedTransactionRepository extends JpaRepository<FailedTransaction, Long> {

    Optional<FailedTransaction> findByTransaction_TransactionId(String transactionId);

    List<FailedTransaction> findByErrorCategory(String errorCategory);

    @Override
    @EntityGraph(attributePaths = {
            "transaction",
            "transaction.sourceAccount",
            "transaction.sourceAccount.customer",
            "transaction.destinationAccount",
            "transaction.destinationAccount.customer"
    })
    Page<FailedTransaction> findAll(Pageable pageable);
}
