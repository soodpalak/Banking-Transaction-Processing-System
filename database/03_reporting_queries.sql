-- Banking Transaction Processing System
-- SQL Reporting Queries
-- MySQL 8+

USE banking_transaction_system;


-- REPORT 1: Top 10 Accounts by Transaction Volume
-- Counts successful transactions involving each account.

SELECT
    a.account_number,
    c.full_name,
    COUNT(t.transaction_id) AS transaction_count
FROM ACCOUNT a
JOIN CUSTOMER c
    ON a.customer_id = c.customer_id
JOIN TRANSACTION t
    ON a.account_id = t.source_account_id
    OR a.account_id = t.destination_account_id
WHERE t.status = 'SUCCESS'
GROUP BY
    a.account_id,
    a.account_number,
    c.full_name
ORDER BY transaction_count DESC
LIMIT 10;


-- REPORT 2: Failed Transactions Grouped by Reason

SELECT
    error_category,
    COUNT(*) AS failure_count
FROM FAILED_TRANSACTION
GROUP BY error_category
ORDER BY failure_count DESC;


-- REPORT 3: Daily Transaction Amount by Type

SELECT
    DATE(created_at) AS transaction_date,
    type AS transaction_type,
    COUNT(*) AS total_transactions,
    SUM(amount) AS total_amount
FROM TRANSACTION
WHERE status = 'SUCCESS'
GROUP BY
    DATE(created_at),
    type
ORDER BY transaction_date DESC, transaction_type;


-- REPORT 4: Accounts with More Than N Transactions
-- Change 5 to the required minimum transaction count.

SELECT
    a.account_number,
    c.full_name,
    COUNT(t.transaction_id) AS transaction_count
FROM ACCOUNT a
JOIN CUSTOMER c
    ON a.customer_id = c.customer_id
JOIN TRANSACTION t
    ON a.account_id = t.source_account_id
    OR a.account_id = t.destination_account_id
WHERE t.status = 'SUCCESS'
GROUP BY
    a.account_id,
    a.account_number,
    c.full_name
HAVING COUNT(t.transaction_id) > 5
ORDER BY transaction_count DESC;


-- REPORT 5: Complete Customer Transaction History
-- Replace 1 with the required customer ID.
-- Includes successful and failed transactions.

WITH customer_transaction_accounts AS (

    -- Transactions involving the source account
    SELECT
        t.transaction_id,
        a.account_id
    FROM ACCOUNT a
    JOIN TRANSACTION t
        ON t.source_account_id = a.account_id
    WHERE a.customer_id = 1

    UNION

    -- Transactions involving the destination account
    SELECT
        t.transaction_id,
        a.account_id
    FROM ACCOUNT a
    JOIN TRANSACTION t
        ON t.destination_account_id = a.account_id
    WHERE a.customer_id = 1

    UNION

    -- Failed transactions with attempted source account
    SELECT
        ft.transaction_id,
        a.account_id
    FROM ACCOUNT a
    JOIN FAILED_TRANSACTION ft
        ON ft.attempted_source_account_id = a.account_id
    WHERE a.customer_id = 1

    UNION

    -- Failed transactions with attempted destination account
    SELECT
        ft.transaction_id,
        a.account_id
    FROM ACCOUNT a
    JOIN FAILED_TRANSACTION ft
        ON ft.attempted_destination_account_id = a.account_id
    WHERE a.customer_id = 1
)

SELECT
    c.customer_id,
    c.full_name,
    ca.account_number AS customer_account,
    t.transaction_id,
    t.type,
    t.amount,
    t.status,
    t.created_at,
    COALESCE(src.account_number, attempted_src.account_number) AS source_account,
    COALESCE(dest.account_number, attempted_dest.account_number) AS destination_account,
    ft.error_category,
    ft.reason AS failure_reason,
    ft.http_status
FROM customer_transaction_accounts cta
JOIN ACCOUNT ca
    ON cta.account_id = ca.account_id
JOIN CUSTOMER c
    ON ca.customer_id = c.customer_id
JOIN TRANSACTION t
    ON cta.transaction_id = t.transaction_id
LEFT JOIN FAILED_TRANSACTION ft
    ON t.transaction_id = ft.transaction_id
LEFT JOIN ACCOUNT src
    ON t.source_account_id = src.account_id
LEFT JOIN ACCOUNT dest
    ON t.destination_account_id = dest.account_id
LEFT JOIN ACCOUNT attempted_src
    ON ft.attempted_source_account_id = attempted_src.account_id
LEFT JOIN ACCOUNT attempted_dest
    ON ft.attempted_destination_account_id = attempted_dest.account_id
WHERE c.customer_id = 1
ORDER BY t.created_at DESC;