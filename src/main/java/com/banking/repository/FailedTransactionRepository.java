
package com.banking.repository;

import com.banking.entity.FailedTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
// Provides database operations for retrieving and searching failed transactions.
public interface FailedTransactionRepository extends JpaRepository<FailedTransaction, Long> {
    // Finds a failed transaction using its associated transaction ID.
    Optional<FailedTransaction> findByTransaction_TransactionId(String transactionId);

    List<FailedTransaction> findByErrorCategory(String errorCategory);
    // Retrieves failed transactions with related account and customer details using pagination.
    @Override
    @EntityGraph(attributePaths = {
            "transaction",
            "transaction.sourceAccount",
            "transaction.sourceAccount.customer",
            "transaction.destinationAccount",
            "transaction.destinationAccount.customer"
    })
    Page<FailedTransaction> findAll(Pageable pageable);
    // Counts failed transactions grouped by their error category.
    @Query(value = """
    SELECT error_category, COUNT(*) AS failure_count
    FROM FAILED_TRANSACTION
    GROUP BY error_category
    """, nativeQuery = true)
    List<Object[]> countFailedTransactionsByCategory();
    // Searches failed transactions by category, reason, transaction type, account number or customer name.
    @Query(
            value = """
        SELECT f FROM FailedTransaction f
        LEFT JOIN f.transaction t
        LEFT JOIN t.sourceAccount sa
        LEFT JOIN sa.customer sc
        LEFT JOIN t.destinationAccount da
        LEFT JOIN da.customer dc
        WHERE
            (:category = '' OR f.errorCategory = :category)
            AND (
                :search = ''
                OR LOWER(f.errorCategory) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(f.reason) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(STR(t.type)) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(sa.accountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(da.accountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(sc.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(dc.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
            )
        """,
            countQuery = """
        SELECT COUNT(f) FROM FailedTransaction f
        LEFT JOIN f.transaction t
        LEFT JOIN t.sourceAccount sa
        LEFT JOIN sa.customer sc
        LEFT JOIN t.destinationAccount da
        LEFT JOIN da.customer dc
        WHERE
            (:category = '' OR f.errorCategory = :category)
            AND (
                :search = ''
                OR LOWER(f.errorCategory) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(f.reason) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(STR(t.type)) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(sa.accountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(da.accountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(sc.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(dc.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
            )
        """
    )
    // Loads related transaction, account and customer details for the search results.
    @EntityGraph(attributePaths = {
            "transaction",
            "transaction.sourceAccount",
            "transaction.sourceAccount.customer",
            "transaction.destinationAccount",
            "transaction.destinationAccount.customer"
    })
    Page<FailedTransaction> searchFailedTransactions(
            @Param("category") String category,
            @Param("search") String search,
            Pageable pageable
    );
}
