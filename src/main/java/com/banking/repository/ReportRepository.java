
package com.banking.repository;

import com.banking.entity.BankTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReportRepository
        extends JpaRepository<BankTransaction, String> {

    // Report 1: Top 10 accounts by successful transaction volume
    @Query(value = """
        SELECT a.account_id,
               a.account_number,
               c.full_name,
               COUNT(DISTINCT t.transaction_id) AS transaction_count
        FROM ACCOUNT a
        JOIN CUSTOMER c ON c.customer_id = a.customer_id
        JOIN `TRANSACTION` t
          ON t.source_account_id = a.account_id
          OR t.destination_account_id = a.account_id
        WHERE t.status = 'SUCCESS'
        GROUP BY a.account_id, a.account_number, c.full_name
        ORDER BY transaction_count DESC
        LIMIT 10
        """, nativeQuery = true)
    List<Object[]> findTop10AccountsByTransactionVolume();

    // Report 2: Failed transactions grouped by category and reason
// Report 2: Failed transactions grouped by category
    @Query(value = """
    SELECT error_category,
           CASE
               WHEN error_category = 'INSUFFICIENT_BALANCE'
                   THEN 'Transaction failed due to insufficient balance'
               ELSE MAX(reason)
           END AS reason,
           COUNT(*) AS failure_count
    FROM FAILED_TRANSACTION
    GROUP BY error_category
    ORDER BY failure_count DESC
    """, nativeQuery = true)
    List<Object[]> findFailedTransactionsByReason();

    // Report 3: Daily successful transaction amount by type
    @Query(value = """
        SELECT DATE(created_at),
               type,
               COUNT(*),
               SUM(amount)
        FROM `TRANSACTION`
        WHERE status = 'SUCCESS'
        GROUP BY DATE(created_at), type
        ORDER BY DATE(created_at) DESC, type
        """, nativeQuery = true)
    List<Object[]> findDailyTransactionAmounts();

    // Report 4: Accounts with more than N transactions
    @Query(value = """
        SELECT a.account_id,
               a.account_number,
               c.full_name,
               COUNT(DISTINCT t.transaction_id) AS transaction_count
        FROM ACCOUNT a
        JOIN CUSTOMER c ON c.customer_id = a.customer_id
        JOIN `TRANSACTION` t
          ON t.source_account_id = a.account_id
          OR t.destination_account_id = a.account_id
        GROUP BY a.account_id, a.account_number, c.full_name
        HAVING COUNT(DISTINCT t.transaction_id) > :threshold
        ORDER BY transaction_count DESC
        """, nativeQuery = true)
    List<Object[]> findAccountsWithMoreThanNTransactions(
            @Param("threshold") long threshold
    );

    // Report 5: Complete transaction history for a customer
    @Query(value = """
        SELECT t.transaction_id,
               t.type,
               t.amount,
               t.status,
               source.account_number,
               destination.account_number,
               t.created_at
        FROM `TRANSACTION` t
        LEFT JOIN ACCOUNT source
          ON source.account_id = t.source_account_id
        LEFT JOIN ACCOUNT destination
          ON destination.account_id = t.destination_account_id
        WHERE source.customer_id = :customerId
           OR destination.customer_id = :customerId
        ORDER BY t.created_at DESC
        """, nativeQuery = true)
    List<Object[]> findCustomerTransactionHistory(
            @Param("customerId") Long customerId
    );
}
