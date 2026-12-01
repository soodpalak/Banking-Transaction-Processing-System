
package com.banking;
import com.banking.dto.DepositRequest;
import com.banking.dto.TransferRequest;
import com.banking.dto.WithdrawalRequest;
import com.banking.service.TransactionService;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@SpringBootTest(properties = {
        "logging.level.com.banking=WARN",
        "spring.jpa.show-sql=false"
})
@Tag("performance")
class BankingPerformanceBenchmark {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    private static final int[] WORKER_COUNTS = {1, 5, 10, 20};

    private static final int CUSTOMER_COUNT = 5;
    private static final int ACCOUNTS_PER_CUSTOMER = 20;
    private static final int TOTAL_ACCOUNTS =
            CUSTOMER_COUNT * ACCOUNTS_PER_CUSTOMER;

    private static final int DEPOSITS = 20_000;
    private static final int WITHDRAWALS = 20_000;
    private static final int TRANSFERS = 10_000;
    private static final int TOTAL_TRANSACTIONS =
            DEPOSITS + WITHDRAWALS + TRANSFERS;

    private static final BigDecimal AMOUNT =
            new BigDecimal("100.00");

    private static final BigDecimal INITIAL_BALANCE =
            new BigDecimal("1000000.00");

    @Test
    void runPerformanceBenchmark() {

        System.out.println("\n");
        System.out.println("==================================================");
        System.out.println("       BANKING PERFORMANCE TEST");
        System.out.println("==================================================");

        // Prepare the dedicated benchmark accounts only once.
        List<Long> accountIds = prepareBenchmarkAccounts();

        // Generate one fixed workload for all worker configurations.
        List<BenchmarkOperation> workload = createWorkload();

        String runId = String.valueOf(System.currentTimeMillis());

        System.out.println("Total accounts      : " + accountIds.size());
        System.out.println("Total transactions  : " + workload.size());
        System.out.println("Deposits            : " + DEPOSITS);
        System.out.println("Withdrawals         : " + WITHDRAWALS);
        System.out.println("Transfers           : " + TRANSFERS);
        System.out.println("Worker configurations: 1, 5, 10, 20");

        HikariDataSource hikariDataSource;

        try {
            hikariDataSource =
                    dataSource.unwrap(HikariDataSource.class);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not access Hikari connection pool metrics",
                    exception
            );
        }

        List<RunMetrics> allResults = new ArrayList<>();

        // Run the exact same workload with each worker count.
        for (int workers : WORKER_COUNTS) {

            System.out.println("\n");
            System.out.println("--------------------------------------------");
            System.out.println("Starting benchmark with " + workers + " workers");
            System.out.println("--------------------------------------------");

            // Reset only the dedicated PERF_BENCH accounts.
            resetBenchmarkAccounts();

            String transactionPrefix =
                    "PB_" + runId + "_" + workers + "_";

            RunMetrics result = executeBenchmark(
                    workers,
                    workload,
                    accountIds,
                    transactionPrefix,
                    hikariDataSource
            );

            allResults.add(result);

            printRunResult(result);
        }

        printComparisonTable(allResults);

        System.out.println("\n");
        System.out.println("========== DIMINISHING RETURNS ANALYSIS ==========");
        System.out.println(
                "1. Database locks: Concurrent transactions may wait "
                        + "for the same account rows."
        );
        System.out.println(
                "2. Connection pool: More workers may wait when all "
                        + "database connections are occupied."
        );
        System.out.println(
                "3. I/O: Database reads, writes, indexes and transaction "
                        + "commits can become bottlenecks."
        );
        System.out.println(
                "4. Contention: Concurrent updates to shared accounts "
                        + "can increase waiting time."
        );
        System.out.println(
                "5. Coordination overhead: Thread scheduling and "
                        + "synchronization also consume time."
        );
        System.out.println(
                "Compare TPS and latency across worker counts to identify "
                        + "where additional workers stop helping."
        );
        System.out.println("==================================================");

        boolean allPassed = allResults.stream().allMatch(
                result ->
                        result.successful == TOTAL_TRANSACTIONS
                                && result.failed == 0
                                && result.actualBalance.compareTo(
                                result.expectedBalance
                        ) == 0
        );

        if (!allPassed) {
            throw new AssertionError(
                    "One or more benchmark runs failed verification. "
                            + "Check the results above."
            );
        }
    }

    private RunMetrics executeBenchmark(
            int workers,
            List<BenchmarkOperation> workload,
            List<Long> accountIds,
            String transactionPrefix,
            HikariDataSource hikariDataSource) {

        ExecutorService executor =
                Executors.newFixedThreadPool(workers);

        ExecutorCompletionService<OperationResult> completionService =
                new ExecutorCompletionService<>(executor);

        HikariPoolMXBean poolBean =
                hikariDataSource.getHikariPoolMXBean();

        AtomicBoolean sampling = new AtomicBoolean(true);
        AtomicInteger peakActiveConnections = new AtomicInteger(0);
        AtomicInteger peakWaitingThreads = new AtomicInteger(0);

        Thread poolMonitor = new Thread(() -> {
            while (sampling.get()) {

                if (poolBean != null) {
                    peakActiveConnections.accumulateAndGet(
                            poolBean.getActiveConnections(),
                            Math::max
                    );

                    peakWaitingThreads.accumulateAndGet(
                            poolBean.getThreadsAwaitingConnection(),
                            Math::max
                    );
                }

                try {
                    Thread.sleep(10);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });

        poolMonitor.setDaemon(true);

        long totalLatency = 0;
        List<Long> latencies = new ArrayList<>(workload.size());

        int taskFailures = 0;

        long startTime = System.nanoTime();

        try {

            poolMonitor.start();

            // Submit the same 50,000 operations for every worker count.
            for (BenchmarkOperation operation : workload) {

                completionService.submit(() -> {

                    long operationStart = System.nanoTime();

                    try {
                        executeOperation(
                                operation,
                                accountIds,
                                transactionPrefix
                        );

                        return new OperationResult(
                                true,
                                System.nanoTime() - operationStart
                        );

                    } catch (Exception exception) {

                        return new OperationResult(
                                false,
                                System.nanoTime() - operationStart
                        );
                    }
                });
            }

            // Wait for every submitted operation to finish.
            for (int i = 0; i < workload.size(); i++) {

                OperationResult operationResult =
                        completionService.take().get();

                latencies.add(operationResult.durationNanos);
                totalLatency += operationResult.durationNanos;

                if (!operationResult.success) {
                    taskFailures++;
                }

                if ((i + 1) % 10_000 == 0) {
                    System.out.println(
                            "Completed: " + (i + 1) + " / "
                                    + TOTAL_TRANSACTIONS
                    );
                }
            }

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Benchmark execution interrupted",
                    exception
            );

        } finally {

            sampling.set(false);
            poolMonitor.interrupt();

            executor.shutdown();

            try {
                executor.awaitTermination(
                        5,
                        java.util.concurrent.TimeUnit.MINUTES
                );
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        long endTime = System.nanoTime();

        double totalSeconds =
                (endTime - startTime) / 1_000_000_000.0;

        Collections.sort(latencies);

        double averageLatencyMs =
                latencies.isEmpty()
                        ? 0
                        : (totalLatency / (double) latencies.size())
                        / 1_000_000.0;

        double p95LatencyMs =
                percentile(latencies, 95);

        double p99LatencyMs =
                percentile(latencies, 99);

        String sqlPrefix = transactionPrefix + "%";

        Integer successful = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM `TRANSACTION` "
                        + "WHERE transaction_id LIKE ? "
                        + "AND status = 'SUCCESS'",
                Integer.class,
                sqlPrefix
        );

        Integer failed = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM `TRANSACTION` "
                        + "WHERE transaction_id LIKE ? "
                        + "AND status = 'FAILED'",
                Integer.class,
                sqlPrefix
        );

        if (successful == null) {
            successful = 0;
        }

        if (failed == null) {
            failed = 0;
        }

        BigDecimal actualBalance = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(balance), 0) "
                        + "FROM ACCOUNT "
                        + "WHERE account_number LIKE 'PERF_BENCH_%'",
                BigDecimal.class
        );

        BigDecimal expectedBalance =
                INITIAL_BALANCE.multiply(
                        BigDecimal.valueOf(TOTAL_ACCOUNTS)
                );

        double tps =
                totalSeconds > 0
                        ? successful / totalSeconds
                        : 0;

        return new RunMetrics(
                workers,
                totalSeconds,
                successful,
                failed,
                taskFailures,
                tps,
                averageLatencyMs,
                p95LatencyMs,
                p99LatencyMs,
                peakActiveConnections.get(),
                peakWaitingThreads.get(),
                hikariDataSource.getMaximumPoolSize(),
                actualBalance,
                expectedBalance
        );
    }

    private void executeOperation(
            BenchmarkOperation operation,
            List<Long> accountIds,
            String transactionPrefix) {

        long sourceAccountId =
                accountIds.get(operation.sourceIndex);

        String transactionId =
                transactionPrefix
                        + operation.type
                        + "_"
                        + operation.sequence;

        if (operation.type == 'D') {

            DepositRequest request = new DepositRequest();

            request.setTransactionId(transactionId);
            request.setAccountId(sourceAccountId);
            request.setAmount(AMOUNT);

            transactionService.deposit(request);

        } else if (operation.type == 'W') {

            WithdrawalRequest request = new WithdrawalRequest();

            request.setTransactionId(transactionId);
            request.setAccountId(sourceAccountId);
            request.setAmount(AMOUNT);

            transactionService.withdraw(request);

        } else {

            long destinationAccountId =
                    accountIds.get(operation.destinationIndex);

            TransferRequest request = new TransferRequest();

            request.setTransactionId(transactionId);
            request.setSourceAccountId(sourceAccountId);
            request.setDestinationAccountId(destinationAccountId);
            request.setAmount(AMOUNT);

            transactionService.transfer(request);
        }
    }

    private List<BenchmarkOperation> createWorkload() {

        List<BenchmarkOperation> operations = new ArrayList<>(
                TOTAL_TRANSACTIONS
        );

        Random random = new Random(42);

        int depositSequence = 0;
        int withdrawalSequence = 0;
        int transferSequence = 0;

        for (int i = 1; i <= TOTAL_TRANSACTIONS; i++) {

            int sourceIndex = random.nextInt(TOTAL_ACCOUNTS);

            int operationType = (i - 1) % 5;

            if (operationType == 0 || operationType == 1) {

                operations.add(
                        new BenchmarkOperation(
                                'D',
                                ++depositSequence,
                                sourceIndex,
                                -1
                        )
                );

            } else if (operationType == 2 || operationType == 3) {

                operations.add(
                        new BenchmarkOperation(
                                'W',
                                ++withdrawalSequence,
                                sourceIndex,
                                -1
                        )
                );

            } else {

                int destinationIndex;

                do {
                    destinationIndex =
                            random.nextInt(TOTAL_ACCOUNTS);
                } while (destinationIndex == sourceIndex);

                operations.add(
                        new BenchmarkOperation(
                                'T',
                                ++transferSequence,
                                sourceIndex,
                                destinationIndex
                        )
                );
            }
        }

        return operations;
    }

    private List<Long> prepareBenchmarkAccounts() {

        List<Long> accountIds = new ArrayList<>();

        for (int customerNumber = 1;
             customerNumber <= CUSTOMER_COUNT;
             customerNumber++) {

            String name =
                    "Performance Benchmark Customer " + customerNumber;

            String email =
                    "perf.benchmark.customer"
                            + customerNumber
                            + "@example.com";

            String phone = "980000000" + customerNumber;

            Long customerId = getOrCreateCustomer(
                    name,
                    email,
                    phone
            );

            for (int accountNumber = 1;
                 accountNumber <= ACCOUNTS_PER_CUSTOMER;
                 accountNumber++) {

                int globalNumber =
                        (customerNumber - 1) * ACCOUNTS_PER_CUSTOMER
                                + accountNumber;

                String accountCode = String.format(
                        "PERF_BENCH_%03d",
                        globalNumber
                );

                accountIds.add(
                        getOrCreateAccount(customerId, accountCode)
                );
            }
        }

        return accountIds;
    }

    private Long getOrCreateCustomer(
            String name,
            String email,
            String phone) {

        List<Map<String, Object>> customers =
                jdbcTemplate.queryForList(
                        "SELECT customer_id, phone "
                                + "FROM CUSTOMER WHERE email = ?",
                        email
                );

        if (!customers.isEmpty()) {

            Map<String, Object> customer = customers.get(0);

            Long customerId =
                    ((Number) customer.get("customer_id")).longValue();

            String existingPhone =
                    String.valueOf(customer.get("phone"));

            if (!existingPhone.equals(phone)) {
                throw new IllegalStateException(
                        "Benchmark customer phone mismatch: " + email
                );
            }

            return customerId;
        }

        Integer phoneCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM CUSTOMER WHERE phone = ?",
                Integer.class,
                phone
        );

        if (phoneCount != null && phoneCount > 0) {
            throw new IllegalStateException(
                    "Benchmark phone already exists: " + phone
            );
        }

        jdbcTemplate.update(
                "INSERT INTO CUSTOMER (full_name, email, phone) "
                        + "VALUES (?, ?, ?)",
                name,
                email,
                phone
        );

        return jdbcTemplate.queryForObject(
                "SELECT customer_id FROM CUSTOMER WHERE email = ?",
                Long.class,
                email
        );
    }

    private Long getOrCreateAccount(
            Long customerId,
            String accountNumber) {

        List<Map<String, Object>> accounts =
                jdbcTemplate.queryForList(
                        "SELECT account_id, customer_id "
                                + "FROM ACCOUNT WHERE account_number = ?",
                        accountNumber
                );

        if (!accounts.isEmpty()) {

            Map<String, Object> account = accounts.get(0);

            Long accountId =
                    ((Number) account.get("account_id")).longValue();

            Long existingCustomerId =
                    ((Number) account.get("customer_id")).longValue();

            if (!existingCustomerId.equals(customerId)) {
                throw new IllegalStateException(
                        "Benchmark account ownership mismatch: "
                                + accountNumber
                );
            }

            return accountId;
        }

        jdbcTemplate.update(
                "INSERT INTO ACCOUNT "
                        + "(customer_id, account_number, balance, status) "
                        + "VALUES (?, ?, ?, 'ACTIVE')",
                customerId,
                accountNumber,
                INITIAL_BALANCE
        );

        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM ACCOUNT WHERE account_number = ?",
                Long.class,
                accountNumber
        );
    }

    private void resetBenchmarkAccounts() {

        jdbcTemplate.update(
                "UPDATE ACCOUNT "
                        + "SET balance = ?, status = 'ACTIVE' "
                        + "WHERE account_number LIKE 'PERF_BENCH_%'",
                INITIAL_BALANCE
        );
    }

    private double percentile(List<Long> values, int percentile) {

        if (values.isEmpty()) {
            return 0;
        }

        int index = (int) Math.ceil(
                (percentile / 100.0) * values.size()
        ) - 1;

        index = Math.max(0, Math.min(index, values.size() - 1));

        return values.get(index) / 1_000_000.0;
    }

    private void printRunResult(RunMetrics result) {

        System.out.println("\n========== RUN RESULT ==========");

        System.out.println("Workers                  : " + result.workers);
        System.out.println("Total transactions       : " + TOTAL_TRANSACTIONS);
        System.out.println("Successful               : " + result.successful);
        System.out.println("Failed (DB)              : " + result.failed);
        System.out.println("Task exceptions          : " + result.taskFailures);

        System.out.printf(
                "Total time               : %.2f seconds%n",
                result.totalSeconds
        );

        System.out.printf(
                "Total time               : %.2f minutes%n",
                result.totalSeconds / 60.0
        );

        System.out.printf(
                "TPS                      : %.2f%n",
                result.tps
        );

        System.out.printf(
                "Average latency          : %.3f ms%n",
                result.averageLatencyMs
        );

        System.out.printf(
                "P95 latency              : %.3f ms%n",
                result.p95LatencyMs
        );

        System.out.printf(
                "P99 latency              : %.3f ms%n",
                result.p99LatencyMs
        );

        System.out.println(
                "Peak active connections  : "
                        + result.peakActiveConnections
                        + " / " + result.maximumPoolSize
        );

        System.out.println(
                "Peak waiting threads     : "
                        + result.peakWaitingThreads
        );

        System.out.println(
                "Expected total balance   : " + result.expectedBalance
        );

        System.out.println(
                "Actual total balance     : " + result.actualBalance
        );

        System.out.println(
                "Balance verification     : "
                        + (result.actualBalance.compareTo(
                        result.expectedBalance
                ) == 0 ? "PASSED" : "FAILED")
        );

        System.out.println("================================");
    }

    private void printComparisonTable(List<RunMetrics> results) {

        System.out.println("\n");
        System.out.println("==============================================================");
        System.out.println("             PERFORMANCE COMPARISON");
        System.out.println("==============================================================");

        System.out.printf(
                "%-9s %-12s %-12s %-10s %-12s %-12s%n",
                "Workers",
                "Time(sec)",
                "Successful",
                "Failed",
                "TPS",
                "Peak Active"
        );

        System.out.println(
                "--------------------------------------------------------------"
        );

        for (RunMetrics result : results) {

            System.out.printf(
                    "%-9d %-12.2f %-12d %-10d %-12.2f %d/%d%n",
                    result.workers,
                    result.totalSeconds,
                    result.successful,
                    result.failed,
                    result.tps,
                    result.peakActiveConnections,
                    result.maximumPoolSize
            );
        }

        System.out.println(
                "=============================================================="
        );

        System.out.println(
                "Additional measurements: average latency, P95, P99, "
                        + "peak waiting threads and balance verification."
        );
    }

    private static class BenchmarkOperation {

        private final char type;
        private final int sequence;
        private final int sourceIndex;
        private final int destinationIndex;

        private BenchmarkOperation(
                char type,
                int sequence,
                int sourceIndex,
                int destinationIndex) {

            this.type = type;
            this.sequence = sequence;
            this.sourceIndex = sourceIndex;
            this.destinationIndex = destinationIndex;
        }
    }

    private static class OperationResult {

        private final boolean success;
        private final long durationNanos;

        private OperationResult(
                boolean success,
                long durationNanos) {

            this.success = success;
            this.durationNanos = durationNanos;
        }
    }

    private static class RunMetrics {

        private final int workers;
        private final double totalSeconds;
        private final int successful;
        private final int failed;
        private final int taskFailures;
        private final double tps;
        private final double averageLatencyMs;
        private final double p95LatencyMs;
        private final double p99LatencyMs;
        private final int peakActiveConnections;
        private final int peakWaitingThreads;
        private final int maximumPoolSize;
        private final BigDecimal actualBalance;
        private final BigDecimal expectedBalance;

        private RunMetrics(
                int workers,
                double totalSeconds,
                int successful,
                int failed,
                int taskFailures,
                double tps,
                double averageLatencyMs,
                double p95LatencyMs,
                double p99LatencyMs,
                int peakActiveConnections,
                int peakWaitingThreads,
                int maximumPoolSize,
                BigDecimal actualBalance,
                BigDecimal expectedBalance) {

            this.workers = workers;
            this.totalSeconds = totalSeconds;
            this.successful = successful;
            this.failed = failed;
            this.taskFailures = taskFailures;
            this.tps = tps;
            this.averageLatencyMs = averageLatencyMs;
            this.p95LatencyMs = p95LatencyMs;
            this.p99LatencyMs = p99LatencyMs;
            this.peakActiveConnections = peakActiveConnections;
            this.peakWaitingThreads = peakWaitingThreads;
            this.maximumPoolSize = maximumPoolSize;
            this.actualBalance = actualBalance;
            this.expectedBalance = expectedBalance;
        }
    }
}
