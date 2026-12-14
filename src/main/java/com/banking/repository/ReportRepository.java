
package com.banking.repository;

import com.banking.entity.BankTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
// Provides database queries for generating banking reports and statistics.
public interface ReportRepository extends JpaRepository<BankTransaction, String> {
    // Retrieves the top 10 accounts based on successful transaction volume.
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
    // Groups failed transactions by error category and calculates failure counts.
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
    // Calculates daily successful transaction counts and total amounts by transaction type.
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
    // Retrieves daily transaction reports with pagination support.
    @Query(
            value = """
            SELECT daily_report.report_date,
                   daily_report.type,
                   daily_report.transaction_count,
                   daily_report.total_amount
            FROM (
                SELECT DATE(created_at) AS report_date,
                       type,
                       COUNT(*) AS transaction_count,
                       SUM(amount) AS total_amount
                FROM `TRANSACTION`
                WHERE status = 'SUCCESS'
                GROUP BY DATE(created_at), type
            ) daily_report
            ORDER BY daily_report.report_date DESC, daily_report.type
            """,
            countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT DATE(created_at), type
                FROM `TRANSACTION`
                WHERE status = 'SUCCESS'
                GROUP BY DATE(created_at), type
            ) daily_report
            """,
            nativeQuery = true
    )
    Page<Object[]> findDailyTransactionAmountsPage(Pageable pageable);
    // Retrieves accounts having more transactions than the specified threshold.
    @Query(
            value = """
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
            """,
            countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT a.account_id
                FROM ACCOUNT a
                JOIN `TRANSACTION` t
                  ON t.source_account_id = a.account_id
                  OR t.destination_account_id = a.account_id
                GROUP BY a.account_id
                HAVING COUNT(DISTINCT t.transaction_id) > :threshold
            ) matching_accounts
            """,
            nativeQuery = true
    )
    Page<Object[]> findAccountsWithMoreThanNTransactions(
            @Param("threshold") long threshold,
            Pageable pageable
    );
    // Retrieves a customer's transaction history filtered by transaction type and pagination.
    @Query(
            value = """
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
            WHERE (source.customer_id = :customerId
                OR destination.customer_id = :customerId)
              AND t.type = :type
            ORDER BY t.created_at DESC
            """,
            countQuery = """
            SELECT COUNT(*)
            FROM `TRANSACTION` t
            LEFT JOIN ACCOUNT source
              ON source.account_id = t.source_account_id
            LEFT JOIN ACCOUNT destination
              ON destination.account_id = t.destination_account_id
            WHERE (source.customer_id = :customerId
                OR destination.customer_id = :customerId)
              AND t.type = :type
            """,
            nativeQuery = true
    )
    Page<Object[]> findCustomerTransactionHistoryPage(
            @Param("customerId") Long customerId,
            @Param("type") String type,
            Pageable pageable
    );
}
