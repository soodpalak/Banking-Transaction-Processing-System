-- Sample seed data for a fresh Banking Transaction Processing System database.
-- Run this script only after 01_schema.sql.
-- Do not run against an existing database containing real or test data.

USE banking_transaction_system;

-- Sample customers
INSERT INTO CUSTOMER (customer_id, full_name, email, phone)
VALUES
    (1, 'Aarav Mehta', 'aarav@example.com', '9876500001'),
    (2, 'Ananya Kapoor', 'ananya@example.com', '9876500002');

-- Sample accounts
-- One customer can have multiple accounts.
INSERT INTO ACCOUNT
    (account_id, customer_id, account_number, balance, status)
VALUES
    (1, 1, 'ACC1001', 20000.00, 'ACTIVE'),
    (2, 1, 'ACC1002', 10000.00, 'ACTIVE'),
    (3, 2, 'ACC1003', 15000.00, 'ACTIVE');

-- Initialize account number generation.
-- The next generated account number will be ACC1001 only if last_number is 1000.
-- Since ACC1001 to ACC1003 are already seeded, next generated number is ACC1004.
INSERT INTO ACCOUNT_NUMBER_SEQUENCE (sequence_name, last_number)
VALUES ('ACCOUNT', 1003);
