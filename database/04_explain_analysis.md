# SQL EXPLAIN Analysis
## Banking Transaction Processing System

**Database:** MySQL 8+
**Purpose:** Analyze execution plans and verify index usage for important reporting queries.

---

## 1. Failed Transactions Grouped by Reason

### Query

```sql
EXPLAIN
SELECT
    error_category,
    COUNT(*) AS failure_count
FROM FAILED_TRANSACTION
GROUP BY error_category
ORDER BY failure_count DESC;
```

### Execution Plan

```text
Sort: failure_count DESC
Stream results
Group aggregate: count(0)
Covering index scan on FAILED_TRANSACTION
using idx_failure_category_date
(cost=6.85 rows=66)
```

### Analysis

- Index used: `idx_failure_category_date`
- Access method: Covering index scan
- Estimated rows: 66
- MySQL reads the required indexed data without separately accessing table rows.
  The index begins with error_category, allowing MySQL to use the index for grouping by error category.

---

## 2. Daily Transaction Amount by Type

### Query

```sql
EXPLAIN
SELECT
    DATE(created_at) AS transaction_date,
    type AS transaction_type,
    COUNT(*) AS total_transactions,
    SUM(amount) AS total_amount
FROM TRANSACTION
WHERE status = 'SUCCESS'
GROUP BY DATE(created_at), type
ORDER BY transaction_date DESC, transaction_type;
```

### Execution Plan

```text
Sort: transaction_date DESC, transaction.type
Table scan on temporary
Aggregate using temporary table
Index lookup on TRANSACTION using
idx_transaction_status_date
(status = 'SUCCESS')
(cost=9869 rows=80810)
```

### Analysis

- Index used: `idx_transaction_status_date`
- Access method: Index lookup
- Filter condition: `status = 'SUCCESS'`
- Estimated rows: 80,810
- MySQL uses the index to locate successful transactions.
- A temporary table is used for grouping by transaction date and type.
- The final results are sorted by date and transaction type.

---

## 3. Customer Transaction History

### Query


The optimized query uses a CTE with four UNION branches to retrieve transactions involving the customer's accounts:

- Transactions involving source accounts.
- Transactions involving destination accounts.
- Failed transactions with attempted source accounts.
- Failed transactions with attempted destination accounts.

`UNION` eliminates duplicate transaction-account combinations.

### Execution Plan

```text
Sort: t.created_at DESC
Stream results (cost=143072 rows=191295)
Nested loop left joins
Nested loop inner joins
Index lookup on ca using idx_account_customer
Index lookup on cta using <auto_key1>
Materialize union CTE customer_transaction_accounts with deduplication
Covering index lookup on t using idx_transaction_source
Covering index lookup on t using idx_transaction_destination
Table scan on FAILED_TRANSACTION (rows=481)
Single-row index lookup on t using PRIMARY
Single-row index lookup on ft using uq_failed_transaction
Single-row index lookups on account tables using PRIMARY
```

### Analysis

- Estimated cost: 143,072
- Estimated rows: 191,295
- Account index used: `idx_account_customer`
- Source transaction index: `idx_transaction_source`
- Destination transaction index: `idx_transaction_destination`
- Failed transaction lookup: `uq_failed_transaction`
- Account and transaction details are retrieved using PRIMARY key lookups.
- `UNION` materialization performs deduplication.
- FAILED_TRANSACTION is accessed using a table scan, with an estimated 481 rows.
- The table scan occurs because attempted_source_account_id and attempted_destination_account_id do not have dedicated indexes.
- Results are sorted by transaction creation date in descending order.

### Optimization Result

The earlier OR-based query caused a full scan of the `TRANSACTION` table.

The optimized UNION-based query uses separate source and destination index lookups instead.

- Previous estimated cost: 524,130
- Optimized estimated cost: 143,072
- Estimated cost reduction: approximately 72.7%

This reduces the optimizer's estimated execution cost and avoids the previous full scan of the `TRANSACTION` table.

---

## Overall Conclusion

The EXPLAIN results confirm that MySQL uses indexes for the three analyzed reporting queries.

| Report | Index / Access Method |
|---|---|
| Failed transactions | `idx_failure_category_date` - Covering index scan |
| Daily transaction summary | `idx_transaction_status_date` - Index lookup |
| Customer history | `idx_account_customer`, `idx_transaction_source`, `idx_transaction_destination`, PRIMARY lookups |

The execution plans also show temporary tables, CTE materialization, sorting and deduplication operations where required.

**Note:** EXPLAIN row counts and costs are optimizer estimates, not actual execution-time measurements. The cost comparison is based on the optimizer's estimated costs from the observed execution plans. These estimates do not represent actual execution time.