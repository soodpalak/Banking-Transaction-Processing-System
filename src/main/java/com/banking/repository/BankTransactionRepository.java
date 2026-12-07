
package com.banking.repository;

import com.banking.entity.BankTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BankTransactionRepository
        extends JpaRepository<BankTransaction, String> {

    List<BankTransaction> findByStatus(String status);

    List<BankTransaction> findByType(String type);

    long countByStatus(String status);

    List<BankTransaction> findTop10ByOrderByCreatedAtDesc();

    Page<BankTransaction> findByStatusAndType(
            String status,
            String type,
            Pageable pageable
    );

    // Search successful transactions across all database records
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

    // Fetch all transactions involving a customer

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
