# Banking Transaction Processing System

A full-stack banking application developed using **Java, Spring Boot, MySQL, and React**. The system supports secure customer operations, administrative management, transaction processing, reporting, and concurrent transaction handling.

## 1. Project Overview

The Banking Transaction Processing System is designed to simulate essential banking operations while maintaining data consistency, transaction integrity, and thread safety.

The application provides separate interfaces for administrators and customers. It uses a Spring Boot REST API for backend processing, MySQL for persistent storage, and React for the frontend.

## 2. Key Features

### Admin Dashboard
- View dashboard statistics.
- Manage customers and bank accounts.
- View successful transactions.
- Monitor failed transactions.
- Access transaction reports.
- Search customer transaction history.
- Review failure categories and transaction details.

### Customer Dashboard
- Customer login using registered details.
- View customer profile and linked accounts.
- Deposit money.
- Withdraw money.
- Transfer money between accounts.
- View paginated transaction history.
- Secure transaction operations using a customer PIN.

### Transaction Processing
- Deposit, withdrawal, and fund transfer.
- Unique transaction ID handling.
- Idempotent transaction processing.
- Duplicate transaction detection.
- Account balance validation.
- Account status validation.
- Transaction rollback on failure.
- Failed transaction tracking and auditing.

### Security
- Spring Security integration.
- BCrypt password and PIN hashing.
- Session-based authentication.
- Role-specific admin and customer access.
- Customer PIN attempt limits and temporary lockout.

### Reporting
- Top accounts by transaction volume.
- Failed transactions grouped by reason.
- Daily transaction summaries by transaction type.
- Accounts exceeding a specified transaction count.
- Customer transaction history.

## 3. Technology Stack

| Component | Technology |
|---|---|
| Backend | Java 17, Spring Boot |
| Backend Framework | Spring MVC, Spring Data JPA |
| Security | Spring Security, BCrypt |
| Database | MySQL |
| ORM | Hibernate |
| Frontend | React, Vite |
| Styling | CSS |
| Charts | Recharts |
| Icons | Lucide React |
| Build Tool | Gradle |
| Testing | JUnit 5 |
| Logging | SLF4J |

## 4. Database Design

The application uses MySQL with the following primary tables:

- `CUSTOMER` – Customer information and authentication data.
- `ACCOUNT` – Customer bank accounts and balances.
- `ACCOUNT_NUMBER_SEQUENCE` – Account number generation.
- `TRANSACTION` – Successful transaction records.
- `FAILED_TRANSACTION` – Failed transaction records.
- `TRANSACTION_AUDIT` – Transaction audit information.

Database scripts are available in the `database/` directory:

| File | Description |
|---|---|
| `01_schema.sql` | Database tables, constraints, indexes and relationships |
| `02_seed_data.sql` | Sample database records |
| `03_reporting_queries.sql` | Reporting and analytical SQL queries |
| `04_explain_analysis.md` | Query execution plan analysis and optimization notes |

## 5. Prerequisites

Install the following before running the application:

- Java 17
- MySQL
- Node.js and npm
- Git

## 6. Installation and Setup

### Step 1: Clone the Repository

```bash
git clone https://github.com/soodpalak/Banking-Transaction-Processing-System.git
cd Banking-Transaction-Processing-System
```

### Step 2: Create the Database

Create the MySQL database:

```sql
CREATE DATABASE banking_transaction_system;
```

Import the SQL scripts in the following order:

1. `database/01_schema.sql`
2. `database/02_seed_data.sql`

Configure your local database connection in `src/main/resources/application.properties`.

Do not commit database passwords or other sensitive credentials.

### Step 3: Run the Backend

From the project root:

```bash
./gradlew bootRun
```

The Spring Boot backend runs on:

`http://localhost:8080`

### Step 4: Run the Frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

The React frontend is available at:

`http://localhost:5173`

## 7. Transaction Integrity and Concurrency

The application includes mechanisms to protect financial data during concurrent operations:

- Pessimistic write locking for account-level transaction processing.
- Consistent account locking order during transfers.
- Database transactions for atomic operations.
- Balance validation before withdrawals and transfers.
- Idempotency checks to prevent duplicate processing.
- Rollback handling when transactions fail.
- Audit records for transaction outcomes.

The transaction isolation level used by the transaction service is `READ_COMMITTED`.

## 8. Testing

Run the automated test suite:

```bash
./gradlew test
```

Run the performance benchmark:

```bash
./gradlew performanceTest
```

The performance benchmark evaluates transaction processing with different worker counts and verifies transaction results and account balance consistency.

## 9. Performance Benchmark Results

The performance benchmark processed **200,000 transactions** across four worker configurations, with 50,000 transactions per configuration.

| Workers (Threads) | Time (sec) | Successful | Failed | TPS | Peak Active |
|---:|---:|---:|---:|---:|---:|
| 1 | 186.53 | 50,000 | 0 | 268.05 | 1/20 |
| 5 | 36.75 | 50,000 | 0 | 1360.58 | 5/20 |
| 10 | 33.45 | 50,000 | 0 | 1494.78 | 10/20 |
| 20 | 30.99 | 50,000 | 0 | 1613.21 | 20/20 |

**Benchmark Summary:**
- Total transactions processed: 200,000
- Successful transactions: 200,000
- Failed transactions: 0
- Worker configurations tested: 1, 5, 10, and 20
- Maximum observed throughput: 1613.21 transactions per second
- Final account balance verification: MATCH
- Transaction audit records verified.

**Observation:** Increasing the number of concurrent workers improved transaction throughput in the recorded benchmark. The 20-worker configuration achieved the highest throughput of 1613.21 TPS, with all 50,000 transactions completing successfully.

## 10. Project Structure

```text
Banking-Transaction-Processing-System/
│
├── database/
│   ├── 01_schema.sql
│   ├── 02_seed_data.sql
│   ├── 03_reporting_queries.sql
│   └── 04_explain_analysis.md
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   └── services/
│   └── package.json
│
├── src/
│   ├── main/
│   │   ├── java/com/banking/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   └── service/
│   │   │
│   │   └── resources/
│   └── test/
│
├── build.gradle
├── settings.gradle
└── README.md
```

## 11. Future Enhancements

- OTP-based customer authentication.
- Additional banking and account management features.
- Enhanced monitoring and operational reporting.
- Further database query optimization.

## 12. Repository

GitHub: https://github.com/soodpalak/Banking-Transaction-Processing-System

---

**Project:** Banking Transaction Processing System
**Backend:** Java & Spring Boot
**Frontend:** React
**Database:** MySQL