
package com.banking.repository;

import com.banking.entity.BankTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
// Provides database operations for retrieving and searching bank transactions.
public interface BankTransactionRepository
        extends JpaRepository<BankTransaction, String> {

    List<BankTransaction> findByStatus(String status);

    List<BankTransaction> findByType(String type);

    long countByStatus(String status);
    // Retrieves the 10 most recently created transactions.
    List<BankTransaction> findTop10ByOrderByCreatedAtDesc();

    Page<BankTransaction> findByStatusAndType(
            String status,
            String type,
            Pageable pageable
    );

    // Searches successful transactions by transaction ID, account number or customer name.
    // Fetches related account and customer details to avoid unnecessary database queries.
    @EntityGraph(attributePaths = {
            "sourceAccount",
            "sourceAccount.customer",
            "destinationAccount",
            "destinationAccount.customer"
    })
    @Query("""
            SELECT t FROM BankTransaction t
            LEFT JOIN t.sourceAccount sa
            LEFT JOIN sa.customer sc
            LEFT JOIN t.destinationAccount da
            LEFT JOIN da.customer dc
            WHERE t.status = 'SUCCESS'
              AND t.type = :type
              AND (
                    LOWER(t.transactionId) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(sa.accountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(da.accountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(sc.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(dc.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                  )
            """)
    Page<BankTransaction> searchSuccessfulTransactions(
            @Param("type") String type,
            @Param("search") String search,
            Pageable pageable
    );

    // Retrieves all transactions in which the customer is the sender or recipient.
    // Loads related account and customer details along with transaction records.
    @EntityGraph(attributePaths = {
            "sourceAccount",
            "sourceAccount.customer",
            "destinationAccount",
            "destinationAccount.customer"
    })
    @Query(
            value = """
                    SELECT DISTINCT t FROM BankTransaction t
                    LEFT JOIN t.sourceAccount sa
                    LEFT JOIN sa.customer sc
                    LEFT JOIN t.destinationAccount da
                    LEFT JOIN da.customer dc
                    WHERE sc.customerId = :customerId
                       OR dc.customerId = :customerId
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT t) FROM BankTransaction t
                    LEFT JOIN t.sourceAccount sa
                    LEFT JOIN sa.customer sc
                    LEFT JOIN t.destinationAccount da
                    LEFT JOIN da.customer dc
                    WHERE sc.customerId = :customerId
                       OR dc.customerId = :customerId
                    """
    )
    Page<BankTransaction> findCustomerTransactions(
            @Param("customerId") Long customerId,
            Pageable pageable
    );

}
