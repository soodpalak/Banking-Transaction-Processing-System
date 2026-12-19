
-- Sample seed data for a fresh Banking Transaction Processing System database.
-- Run this script only after 01_schema.sql.
-- Do not run against an existing database containing real or test data.

USE banking_transaction_system;


-- 1. Sample customers
INSERT INTO CUSTOMER (customer_id, full_name, email, phone)
VALUES
    (1, 'Aarav Mehta', 'aarav@example.com', '9876500001'),
    (2, 'Ananya Kapoor', 'ananya@example.com', '9876500002');


-- 2. Sample accounts
-- One customer can have multiple accounts.
INSERT INTO ACCOUNT
    (account_id, customer_id, account_number, balance, status)
VALUES
    (1, 1, 'ACC1001', 20000.00, 'ACTIVE'),
    (2, 1, 'ACC1002', 10000.00, 'ACTIVE'),
    (3, 2, 'ACC1003', 15000.00, 'ACTIVE');


-- 3. Initialize account number generation.
-- Since ACC1001 to ACC1003 are already seeded, next generated number is ACC1004.
INSERT INTO ACCOUNT_NUMBER_SEQUENCE (sequence_name, last_number)
VALUES ('ACCOUNT', 1003);


-- 4. Sample successful transactions
-- These transactions represent deposits, withdrawals and transfers.
-- Account balances are kept consistent with the seeded transactions.
INSERT INTO `TRANSACTION`
    (transaction_id, type, amount, status, source_account_id, destination_account_id)
VALUES
    ('SEED_DEP_001', 'DEPOSIT', 28000.00, 'SUCCESS', NULL, 1),
    ('SEED_WD_001', 'WITHDRAWAL', 5000.00, 'SUCCESS', 1, NULL),
    ('SEED_TR_001', 'TRANSFER', 3000.00, 'SUCCESS', 1, 2),
    ('SEED_DEP_002', 'DEPOSIT', 9000.00, 'SUCCESS', NULL, 2),
    ('SEED_WD_002', 'WITHDRAWAL', 2000.00, 'SUCCESS', 2, NULL),
    ('SEED_DEP_003', 'DEPOSIT', 15000.00, 'SUCCESS', NULL, 3);


-- 5. Sample failed transactions
-- Failed transactions are stored separately for reporting and audit purposes.
INSERT INTO `TRANSACTION`
    (transaction_id, type, amount, status, source_account_id, destination_account_id)
VALUES
    ('SEED_FAIL_001', 'WITHDRAWAL', 50000.00, 'FAILED', 1, NULL),
    ('SEED_FAIL_002', 'WITHDRAWAL', 0.00, 'FAILED', 1, NULL),
    ('SEED_FAIL_003', 'TRANSFER', 2000.00, 'FAILED', 2, 3),
    ('SEED_FAIL_004', 'WITHDRAWAL', 1000.00, 'FAILED', NULL, NULL);


INSERT INTO FAILED_TRANSACTION
    (transaction_id, error_category, reason, http_status, response_message,
     attempted_source_account_id, attempted_destination_account_id)
VALUES
    ('SEED_FAIL_001', 'INSUFFICIENT_BALANCE',
     'Insufficient balance for withdrawal',
     400, 'Insufficient balance', 1, NULL),

    ('SEED_FAIL_002', 'INVALID_AMOUNT',
     'Withdrawal amount must be greater than zero',
     400, 'Invalid transaction amount', 1, NULL),

    ('SEED_FAIL_003', 'ACCOUNT_INACTIVE',
     'Destination account is inactive',
     400, 'Account is inactive', 2, 3),

    ('SEED_FAIL_004', 'ACCOUNT_NOT_FOUND',
     'Requested account could not be found',
     404, 'Account not found', NULL, NULL);


-- 6. Sample transaction audit records
-- Audit records maintain a history of successful and failed transactions.
INSERT INTO TRANSACTION_AUDIT
    (transaction_id, event_type, thread_name, duration_ms, details)
VALUES
    ('SEED_DEP_001', 'TRANSACTION_SUCCESS', 'seed-data', 12, 'Sample deposit completed'),
    ('SEED_WD_001', 'TRANSACTION_SUCCESS', 'seed-data', 10, 'Sample withdrawal completed'),
    ('SEED_TR_001', 'TRANSACTION_SUCCESS', 'seed-data', 18, 'Sample transfer completed'),
    ('SEED_DEP_002', 'TRANSACTION_SUCCESS', 'seed-data', 11, 'Sample deposit completed'),
    ('SEED_WD_002', 'TRANSACTION_SUCCESS', 'seed-data', 9, 'Sample withdrawal completed'),
    ('SEED_DEP_003', 'TRANSACTION_SUCCESS', 'seed-data', 13, 'Sample deposit completed'),
    ('SEED_FAIL_001', 'TRANSACTION_FAILED', 'seed-data', 8, 'Insufficient balance'),
    ('SEED_FAIL_002', 'TRANSACTION_FAILED', 'seed-data', 5, 'Invalid amount'),
    ('SEED_FAIL_003', 'TRANSACTION_FAILED', 'seed-data', 7, 'Inactive destination account'),
    ('SEED_FAIL_004', 'TRANSACTION_FAILED', 'seed-data', 6, 'Account not found');


-- 7. Sample beneficiaries
-- Customer accounts can save other accounts as beneficiaries.
INSERT INTO BENEFICIARY
    (owner_account_id, beneficiary_account_id)
VALUES
    (1, 2),
    (1, 3),
    (2, 3);
