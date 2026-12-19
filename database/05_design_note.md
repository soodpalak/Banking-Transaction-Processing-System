# Banking Transaction Processing System – Design Note

## 1. Purpose

This document explains the key backend, database, transaction-integrity, concurrency, and indexing decisions used in the Banking Transaction Processing System.

The design focuses on preventing incorrect account balances, handling concurrent requests safely, supporting reliable transaction retries, and keeping transaction history auditable.

## 2. Application Architecture

The application follows a layered Spring Boot architecture:

1. **Frontend:** React admin and customer dashboards call backend REST APIs.
2. **Controllers:** Spring MVC controllers receive HTTP requests, validate request payloads, and return API responses.
3. **Services:** Business rules and transaction workflows are implemented in service classes.
4. **Repositories:** Spring Data JPA repositories handle database access.
5. **Database:** MySQL stores customers, accounts, beneficiaries, transactions, failed transactions, account-number sequence data, and audit records.

This separation keeps HTTP handling, business logic, and persistence responsibilities distinct. It also makes service-level behavior easier to test.

## 3. Transaction Management and Data Integrity

### 3.1 Atomic transaction processing

Money movement is performed inside database-managed transactions. A transfer must debit the source account and credit the destination account as one logical operation.

If any required operation fails, the database transaction is rolled back so that a partial transfer is not committed. This protects the account balances from being left in an inconsistent state.

### 3.2 Isolation level

The transaction workflow uses **READ_COMMITTED** isolation.

This prevents a transaction from reading uncommitted changes made by another transaction. Explicit account-row locking is used for balance-changing operations, so the design does not rely on isolation level alone to serialize updates to the same account.

### 3.3 Account status and balance validation

Before a balance-changing operation is completed, the service validates the relevant account state and operation rules. These include:

- The account exists.
- The account is in an allowed status, such as `ACTIVE`.
- The transaction amount is valid and positive.
- A withdrawal or transfer does not exceed the available balance.
- A transfer uses distinct, valid source and destination accounts.

Database constraints, foreign keys, unique constraints, and application-level validation provide complementary protection. Application validation gives meaningful API errors; database constraints protect stored data against invalid writes.

## 4. Concurrency and Locking Strategy

### 4.1 Pessimistic row-level locking

The application uses pessimistic write locking for accounts involved in balance-changing operations. The repository provides a `PESSIMISTIC_WRITE` query for loading an account for update.

The lock is held within the database transaction while the service validates and updates the account. If two requests attempt to modify the same account concurrently, the database serializes access to that account row rather than allowing both requests to update a stale balance.

This is important for cases such as two simultaneous withdrawals from one account.

### 4.2 Lock ordering for transfers

A transfer touches two account rows. To reduce the risk of deadlocks when two transfers involve the same accounts in opposite directions, the service acquires account locks in ascending account-ID order.

For example, a transfer between account IDs 10 and 20 locks account 10 before account 20, regardless of transfer direction. Consistent lock ordering reduces circular-wait scenarios.

### 4.3 Why this approach was selected

Pessimistic locking is appropriate for this workflow because account balances are shared, correctness is more important than allowing conflicting updates to proceed simultaneously, and the critical section is limited to the database transaction.

The trade-off is that competing operations on the same account may wait for a lock. This is preferable to accepting an incorrect balance.

## 5. Idempotency and Duplicate Request Handling

Transaction requests include a client-supplied transaction ID used as an idempotency key.

The service checks whether that transaction ID has already been processed:

- If the ID is new, the transaction is processed and stored.
- If the same ID is received again with the same transaction details, the previously processed result is treated as a replay; the balance is not changed again.
- If the same ID is reused with different transaction details, the request is rejected as a conflict.
- A previously failed transaction is not silently processed as a new successful transaction when replayed with the same ID.

The implementation checks for an existing transaction before the account-locking work and checks again after obtaining the relevant locks. The second check helps handle concurrent requests that arrive with the same transaction ID.

A database uniqueness constraint on the transaction identifier provides an additional integrity boundary. Application-level replay handling and the database constraint work together; the constraint alone is not the complete idempotency mechanism.

## 6. Failed Transactions and Audit Trail

Failed operations are recorded separately from successful transactions.

The `FAILED_TRANSACTION` table stores failure information, including the transaction identifier, failure category, attempted account references where available, and HTTP status. This supports the failed-transactions screen and failure reporting without presenting failed operations as successful balance movements.

The `TRANSACTION_AUDIT` table stores transaction-related audit events and timestamps. Audit records help trace transaction processing and investigate failures or rollbacks.

The `BENEFICIARY` table stores saved beneficiary relationships between accounts. It references the owning account and the beneficiary account separately, allowing an account holder to save another account as a recipient. A uniqueness constraint prevents the same beneficiary account from being added more than once by the same owner, and a check constraint prevents an account from being added as its own beneficiary.

The application also uses structured logging and centralized exception handling so that operational events and API errors can be diagnosed without relying only on database records.

## 7. Account Number Generation

Account numbers are generated using the `ACCOUNT_NUMBER_SEQUENCE` table rather than by counting existing accounts.

The sequence row is updated under controlled database access so concurrent customer creation requests do not generate the same account number. A unique constraint on the account number provides a further safeguard.

This avoids deriving the next account number from a query such as `MAX(account_number) + 1`, which is vulnerable to concurrent requests.

## 8. Database Indexing Decisions

Indexes are selected to support frequently used filters, joins, uniqueness checks, and reporting queries.

The schema and reporting analysis include indexes for the following access patterns:

- **Customer lookup:** unique email and phone fields support customer lookup and prevent duplicate contact details.
- **Account lookup:** account number and customer relationship indexes support account retrieval and customer account listing.
- **Beneficiary management:** the owner-account and beneficiary-account relationships support retrieving saved beneficiaries and resolving beneficiary accounts. A unique owner/beneficiary pair prevents duplicate entries.
- **Transaction history:** source-account, destination-account, status, and creation-time indexes support transaction history and daily reporting.
- **Failed transaction reporting:** failure-category and date indexing supports grouping/filtering failed transactions.
- **Audit history:** transaction and event-time indexing supports retrieval of audit events for a transaction.

The exact index definitions are maintained in `01_schema.sql`. Actual query plans and observed EXPLAIN output are documented separately in `04_explain_analysis.md`.

Indexes improve read and lookup performance but add storage and write overhead. Therefore, indexes are tied to actual application and reporting access patterns rather than being added indiscriminately.

## 9. Testing and Performance Validation

The implementation is supported by automated service-level tests for transaction behavior. The separate performance benchmark evaluates concurrent transaction processing across different worker configurations.

Each worker configuration was tested independently with 50,000 transactions, resulting in a total of 200,000 successful transactions across four benchmark runs. The recorded runs completed all 200,000 transactions successfully, with zero failed benchmark operations, and the final balance verification matched.

| Workers | Time (seconds) | Successful | Failed | Throughput (TPS) | Peak active workers |
|---:|---:|---:|---:|---:|---:|
| 1 | 186.53 | 50,000 | 0 | 268.05 | 1/20 |
| 5 | 36.75 | 50,000 | 0 | 1,360.58 | 5/20 |
| 10 | 33.45 | 50,000 | 0 | 1,494.78 | 10/20 |
| 20 | 30.99 | 50,000 | 0 | 1,613.21 | 20/20 |

Across the four runs, 200,000 transactions were successful and zero benchmark transactions failed. Audit records and final account balances were verified by the benchmark checks.

The benchmark results are environment-specific and should be interpreted as measurements from the recorded local test environment, not as a production capacity guarantee.

## 10. Security Considerations

- Spring Security protects administrative endpoints.
- Customer access uses session-based authentication.
- Customer PINs are stored as BCrypt hashes rather than plaintext.
- Customer transaction operations validate the PIN before processing.
- Sensitive local configuration, such as database credentials, must remain outside source control.
- API validation and centralized exception handling return controlled error responses.

## 11. Related Project Documents

| File | Purpose |
|---|---|
| `01_schema.sql` | Database tables, constraints, relationships, and indexes |
| `02_seed_data.sql` | Sample data for a fresh database |
| `03_reporting_queries.sql` | Reporting SQL queries |
| `04_explain_analysis.md` | EXPLAIN plans and query analysis |
| `banking_system_er_diagram.png/.pdf` | Entity-relationship diagram |
| `banking_system_architecture_diagram.png/.pdf` | Application architecture diagram |

## 12. Summary

The system combines database transactions, pessimistic account-row locking, consistent lock ordering, idempotency checks, database constraints, beneficiary management, failure records, audit events, and targeted indexes to protect transaction integrity.

These decisions are intended to make concurrent money movement predictable, prevent duplicate processing, support investigation of failed operations, and provide a clear basis for testing and performance evaluation.
