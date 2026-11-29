
package com.banking;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.jpa.show-sql=false",
                "logging.level.root=WARN",
                "logging.level.com.banking=WARN",
                "logging.level.org.hibernate.SQL=WARN"
        }
)
@Tag("performance")
class BankingPerformanceBenchmark {

    private static final long ACCOUNT_A_ID = 18L;
    private static final long ACCOUNT_B_ID = 19L;

    private static final String ACCOUNT_A_NUMBER = "PERF_ACCOUNT_001";
    private static final String ACCOUNT_B_NUMBER = "PERF_ACCOUNT_002";

    private static final BigDecimal INITIAL_A =
            new BigDecimal("5000000.00");

    private static final BigDecimal INITIAL_B =
            new BigDecimal("1000000.00");

    private static final BigDecimal EXPECTED_A =
            new BigDecimal("4000000.00");

    private static final BigDecimal EXPECTED_B =
            new BigDecimal("2000000.00");

    private static final int TOTAL_REQUESTS = 50_000;

    private static final int DEPOSIT_COUNT = 20_000;
    private static final int WITHDRAWAL_COUNT = 20_000;
    private static final int TRANSFER_COUNT = 10_000;

    private static final int PROGRESS_INTERVAL = 1_000;

    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(20))
                    .build();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.security.username}")
    private String username;

    @Value("${app.security.password}")
    private String password;

    record BenchmarkRequest(String endpoint, String body) {
    }

    record BenchmarkResponse(int statusCode, String message) {
    }

    @Test
    void benchmarkWithDifferentWorkerThreads() throws Exception {

        int[] workerCounts = {1};
      //  int[] workerCounts = {5};
     //   int[] workerCounts = {10};
      //  int[] workerCounts = {20};

        System.out.println("\n======================================");
        System.out.println(" BANKING PERFORMANCE BENCHMARK");
        System.out.println(" Total transactions per run: " + TOTAL_REQUESTS);
        System.out.println("======================================\n");

        for (int workerCount : workerCounts) {

            System.out.println("\n--------------------------------------");
            System.out.println("Starting benchmark with "
                    + workerCount + " worker thread(s)");
            System.out.println("--------------------------------------");

            resetPerformanceAccounts();

            String runId = UUID.randomUUID()
                    .toString()
                    .substring(0, 8);

            String transactionPrefix =
                    "PERF_" + workerCount + "_" + runId + "_";

            List<BenchmarkRequest> requests =
                    createWorkload(workerCount, runId);

            long startTime = System.currentTimeMillis();

            int[] resultCounts =
                    executeBenchmark(requests, workerCount);

            long endTime = System.currentTimeMillis();

            long durationMs = endTime - startTime;

            int created = resultCounts[0];
            int replayed = resultCounts[1];
            int failed = resultCounts[2];

            long databaseTransactions =
                    countTransactions(transactionPrefix);

            long successfulTransactions =
                    countSuccessfulTransactions(transactionPrefix);

            BigDecimal finalBalanceA = getBalance(ACCOUNT_A_ID);
            BigDecimal finalBalanceB = getBalance(ACCOUNT_B_ID);

            double seconds = durationMs / 1000.0;

            double transactionsPerSecond =
                    seconds > 0
                            ? TOTAL_REQUESTS / seconds
                            : 0;

            System.out.println("\n========== BENCHMARK RESULT ==========");
            System.out.println("Worker threads       : " + workerCount);
            System.out.println("Total requests       : " + TOTAL_REQUESTS);
            System.out.println("HTTP 201 responses   : " + created);
            System.out.println("HTTP 200 responses   : " + replayed);
            System.out.println("Failed requests      : " + failed);
            System.out.println("Database transactions: " + databaseTransactions);
            System.out.println("Successful in DB     : " + successfulTransactions);
            System.out.println("Execution time       : " + seconds + " seconds");
            System.out.println("Throughput            : "
                    + String.format(Locale.ROOT, "%.2f", transactionsPerSecond)
                    + " transactions/second");
            System.out.println("Account A balance    : " + finalBalanceA);
            System.out.println("Account B balance    : " + finalBalanceB);
            System.out.println("======================================\n");

            assertEquals(0, failed,
                    "Some HTTP requests failed for " + workerCount + " threads");

            assertEquals(TOTAL_REQUESTS, databaseTransactions,
                    "Database transaction count mismatch");

            assertEquals(TOTAL_REQUESTS, successfulTransactions,
                    "Not all transactions were successful");

            assertEquals(
                    TOTAL_REQUESTS,
                    created + replayed,
                    "Every request must receive a successful HTTP response"
            );

            assertEquals(EXPECTED_A, finalBalanceA,
                    "Account A final balance mismatch");

            assertEquals(EXPECTED_B, finalBalanceB,
                    "Account B final balance mismatch");

            System.out.println("Benchmark with " + workerCount
                    + " threads completed successfully.");
        }

        System.out.println("\nALL PERFORMANCE BENCHMARKS COMPLETED.");
    }

    private void resetPerformanceAccounts() {

        int updatedA = jdbcTemplate.update(
                """
                UPDATE account
                SET balance = ?, status = 'ACTIVE'
                WHERE account_id = ? AND account_number = ?
                """,
                INITIAL_A,
                ACCOUNT_A_ID,
                ACCOUNT_A_NUMBER
        );

        int updatedB = jdbcTemplate.update(
                """
                UPDATE account
                SET balance = ?, status = 'ACTIVE'
                WHERE account_id = ? AND account_number = ?
                """,
                INITIAL_B,
                ACCOUNT_B_ID,
                ACCOUNT_B_NUMBER
        );

        assertEquals(1, updatedA,
                "Performance account A was not found");

        assertEquals(1, updatedB,
                "Performance account B was not found");

        System.out.println("Performance accounts reset successfully.");
    }

    private List<BenchmarkRequest> createWorkload(
            int workerCount,
            String runId) {

        List<BenchmarkRequest> requests =
                new ArrayList<>(TOTAL_REQUESTS);

        String prefix =
                "PERF_" + workerCount + "_" + runId + "_";

        for (int i = 1; i <= DEPOSIT_COUNT; i++) {

            String id = prefix
                    + "D"
                    + String.format(Locale.ROOT, "%05d", i);

            requests.add(new BenchmarkRequest(
                    "/api/transactions/deposit",
                    """
                    {
                      "transactionId": "%s",
                      "accountId": %d,
                      "amount": 100
                    }
                    """.formatted(id, ACCOUNT_A_ID)
            ));

            String withdrawalId = prefix
                    + "W"
                    + String.format(Locale.ROOT, "%05d", i);

            requests.add(new BenchmarkRequest(
                    "/api/transactions/withdraw",
                    """
                    {
                      "transactionId": "%s",
                      "accountId": %d,
                      "amount": 100
                    }
                    """.formatted(withdrawalId, ACCOUNT_A_ID)
            ));

            if (i <= TRANSFER_COUNT) {

                String transferId = prefix
                        + "T"
                        + String.format(Locale.ROOT, "%05d", i);

                requests.add(new BenchmarkRequest(
                        "/api/transactions/transfer",
                        """
                        {
                          "transactionId": "%s",
                          "sourceAccountId": %d,
                          "destinationAccountId": %d,
                          "amount": 100
                        }
                        """.formatted(
                                transferId,
                                ACCOUNT_A_ID,
                                ACCOUNT_B_ID
                        )
                ));
            }
        }

        assertEquals(TOTAL_REQUESTS, requests.size());

        return requests;
    }

    private int[] executeBenchmark(
            List<BenchmarkRequest> requests,
            int workerCount) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(workerCount);

        CompletionService<BenchmarkResponse> completionService =
                new ExecutorCompletionService<>(executor);

        int created = 0;
        int replayed = 0;
        int failed = 0;

        List<String> errors = new ArrayList<>();

        int nextRequest = 0;
        int completed = 0;

        int maxInFlight = workerCount * 2;

        long startTime = System.currentTimeMillis();

        try {

            // Initially submit only a limited number of requests.
            while (nextRequest < requests.size()
                    && nextRequest < maxInFlight) {

                submitRequest(
                        completionService,
                        requests.get(nextRequest)
                );

                nextRequest++;
            }

            while (completed < requests.size()) {

                Future<BenchmarkResponse> future =
                        completionService.take();

                BenchmarkResponse response = future.get();

                completed++;

                if (response.statusCode() == 201) {
                    created++;
                } else if (response.statusCode() == 200) {
                    replayed++;
                } else {
                    failed++;

                    if (errors.size() < 10) {
                        errors.add(
                                "HTTP " + response.statusCode()
                                        + ": " + response.message()
                        );
                    }
                }

                // Submit another request when one finishes.
                if (nextRequest < requests.size()) {

                    submitRequest(
                            completionService,
                            requests.get(nextRequest)
                    );

                    nextRequest++;
                }

                if (completed % PROGRESS_INTERVAL == 0
                        || completed == requests.size()) {

                    double elapsed =
                            (System.currentTimeMillis() - startTime)
                                    / 1000.0;

                    System.out.printf(
                            Locale.ROOT,
                            "Progress: %d / %d | Elapsed: %.1f seconds%n",
                            completed,
                            requests.size(),
                            elapsed
                    );
                }
            }

        } finally {

            executor.shutdownNow();
        }

        if (!errors.isEmpty()) {
            System.out.println("\nFirst request errors:");

            for (String error : errors) {
                System.out.println(error);
            }
        }

        return new int[]{created, replayed, failed};
    }

    private void submitRequest(
            CompletionService<BenchmarkResponse> completionService,
            BenchmarkRequest request) {

        completionService.submit(
                () -> sendRequest(request)
        );
    }


    private BenchmarkResponse sendRequest(
            BenchmarkRequest request) {

        String credentials = username + ":" + password;

        String encodedCredentials =
                Base64.getEncoder().encodeToString(
                        credentials.getBytes(StandardCharsets.UTF_8)
                );

        HttpRequest httpRequest =
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                        + port
                                        + request.endpoint()
                        ))
                        .timeout(Duration.ofMinutes(3))
                        .header(
                                "Authorization",
                                "Basic " + encodedCredentials
                        )
                        .header(
                                "Content-Type",
                                "application/json"
                        )
                        .POST(
                                HttpRequest.BodyPublishers.ofString(
                                        request.body()
                                )
                        )
                        .build();

        int maxAttempts = 3;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {

            try {

                HttpResponse<String> response =
                        HTTP_CLIENT.send(
                                httpRequest,
                                HttpResponse.BodyHandlers.ofString()
                        );

                return new BenchmarkResponse(
                        response.statusCode(),
                        response.body()
                );

            } catch (java.net.http.HttpTimeoutException exception) {

                if (attempt == maxAttempts) {
                    return new BenchmarkResponse(
                            -1,
                            "Timeout after " + maxAttempts + " attempts: "
                                    + exception.getMessage()
                    );
                }

                System.out.println(
                        "Request timed out. Retrying same transaction ID. Attempt: "
                                + (attempt + 1)
                );

            } catch (java.io.IOException exception) {

                if (attempt == maxAttempts) {
                    return new BenchmarkResponse(
                            -1,
                            "Request failed after " + maxAttempts + " attempts: "
                                    + exception.getMessage()
                    );
                }

                System.out.println(
                        "Network error. Retrying. Attempt: "
                                + (attempt + 1)
                );

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

                return new BenchmarkResponse(
                        -1,
                        "Request interrupted: " + exception.getMessage()
                );
            }

            try {
                Thread.sleep(300);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();

                return new BenchmarkResponse(
                        -1,
                        "Retry interrupted: " + exception.getMessage()
                );
            }
        }

        return new BenchmarkResponse(-1, "Request failed after retries");
    }


    private long countTransactions(String prefix) {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM `transaction`
                WHERE transaction_id LIKE ?
                """,
                Long.class,
                prefix + "%"
        );

        return count == null ? 0 : count;
    }

    private long countSuccessfulTransactions(String prefix) {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM `transaction`
                WHERE transaction_id LIKE ?
                  AND status = 'SUCCESS'
                """,
                Long.class,
                prefix + "%"
        );

        return count == null ? 0 : count;
    }

    private BigDecimal getBalance(long accountId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT balance
                FROM account
                WHERE account_id = ?
                """,
                BigDecimal.class,
                accountId
        );
    }
}
