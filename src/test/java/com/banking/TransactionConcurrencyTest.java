
package com.banking;

import org.junit.jupiter.api.BeforeEach;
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
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TransactionConcurrencyTest {

    private static final Long TEST_ACCOUNT_ID = 6L;

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.security.username}")
    private String username;

    @Value("${app.security.password}")
    private String password;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void resetDedicatedTestAccount() {

        int updatedRows = jdbcTemplate.update(
                """
                UPDATE ACCOUNT
                SET balance = 10000.00, status = 'ACTIVE'
                WHERE account_id = ?
                AND account_number = ?
                """,
                TEST_ACCOUNT_ID,
                "TEST_CONCURRENCY_001"
        );

        assertEquals(1, updatedRows,
                "Dedicated testing account was not found");
    }

    @Test
    void shouldPreventNegativeBalanceDuringConcurrentWithdrawals()
            throws Exception {

        String transactionId1 =
                "CONCURRENCY_7000_" + UUID.randomUUID();

        String transactionId2 =
                "CONCURRENCY_5000_" + UUID.randomUUID();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<HttpResponse<String>> withdrawal7000 =
                    executor.submit(() -> {
                        ready.countDown();
                        start.await();
                        return sendWithdrawal(transactionId1, 7000.00);
                    });

            Future<HttpResponse<String>> withdrawal5000 =
                    executor.submit(() -> {
                        ready.countDown();
                        start.await();
                        return sendWithdrawal(transactionId2, 5000.00);
                    });

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            // Start both requests together.
            start.countDown();

            HttpResponse<String> response1 =
                    withdrawal7000.get(30, TimeUnit.SECONDS);

            HttpResponse<String> response2 =
                    withdrawal5000.get(30, TimeUnit.SECONDS);

            int status1 = response1.statusCode();
            int status2 = response2.statusCode();

            System.out.println("₹7000 response: " + status1);
            System.out.println("₹7000 body: " + response1.body());

            System.out.println("₹5000 response: " + status2);
            System.out.println("₹5000 body: " + response2.body());

            int successCount = 0;
            int failureCount = 0;

            if (status1 == 201) successCount++;
            else if (status1 == 400) failureCount++;

            if (status2 == 201) successCount++;
            else if (status2 == 400) failureCount++;

            assertEquals(1, successCount,
                    "Exactly one withdrawal should succeed");

            assertEquals(1, failureCount,
                    "Exactly one withdrawal should fail");

            BigDecimal finalBalance = jdbcTemplate.queryForObject(
                    "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                    BigDecimal.class,
                    TEST_ACCOUNT_ID
            );

            System.out.println("Final balance: ₹" + finalBalance);

            assertTrue(finalBalance.compareTo(BigDecimal.ZERO) >= 0,
                    "Account balance must never become negative");

            assertTrue(
                    finalBalance.compareTo(new BigDecimal("3000.00")) == 0
                            || finalBalance.compareTo(new BigDecimal("5000.00")) == 0,
                    "Final balance should be ₹3000 or ₹5000"
            );

            Integer successTransactions = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM `TRANSACTION`
                    WHERE transaction_id IN (?, ?)
                    AND status = 'SUCCESS'
                    """,
                    Integer.class,
                    transactionId1,
                    transactionId2
            );

            Integer failedTransactions = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM `TRANSACTION`
                    WHERE transaction_id IN (?, ?)
                    AND status = 'FAILED'
                    """,
                    Integer.class,
                    transactionId1,
                    transactionId2
            );

            assertEquals(1, successTransactions);
            assertEquals(1, failedTransactions);

            System.out.println("Successful transactions: " + successTransactions);
            System.out.println("Failed transactions: " + failedTransactions);

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldRollbackFailedWithdrawalAndRecordFailure() throws Exception {

        String transactionId = "ROLLBACK_TEST_" + UUID.randomUUID();

        // Account balance is reset to ₹10,000 by @BeforeEach.
        // Attempt to withdraw more than the available balance.
        HttpResponse<String> response = sendWithdrawal(transactionId, 15000.00);

        assertEquals(400, response.statusCode(),
                "Withdrawal should fail due to insufficient balance");

        // Verify that the account balance remains unchanged.
        BigDecimal finalBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                BigDecimal.class,
                TEST_ACCOUNT_ID
        );

        assertEquals(0, new BigDecimal("10000.00").compareTo(finalBalance),
                "Balance must remain unchanged after failed withdrawal");

        // Verify that the failed transaction was persisted.
        String transactionStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM `TRANSACTION` WHERE transaction_id = ?",
                String.class,
                transactionId
        );

        assertEquals("FAILED", transactionStatus);

        // Verify that failure details were recorded separately.
        Integer failureCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM FAILED_TRANSACTION WHERE transaction_id = ?",
                Integer.class,
                transactionId
        );

        assertEquals(1, failureCount,
                "One failure record should exist");

        // Verify that the failure audit was recorded.
        Integer auditCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM TRANSACTION_AUDIT
                WHERE transaction_id = ?
                  AND event_type = 'TRANSACTION_FAILED'
                """,
                Integer.class,
                transactionId
        );

        assertEquals(1, auditCount,
                "One failure audit entry should exist");

        System.out.println("Rollback test passed");
        System.out.println("HTTP Status: " + response.statusCode());
        System.out.println("Final balance: ₹" + finalBalance);
        System.out.println("Transaction status: " + transactionStatus);
        System.out.println("Failure records: " + failureCount);
        System.out.println("Failure audit records: " + auditCount);
    }

    @Test
    void shouldRepeatedlyPreventNegativeBalanceAcross20ConcurrentRounds()
            throws Exception {

        for (int round = 1; round <= 20; round++) {

            // Reset only the dedicated concurrency test account.
            int updatedRows = jdbcTemplate.update(
                    """
                    UPDATE ACCOUNT
                    SET balance = 10000.00, status = 'ACTIVE'
                    WHERE account_id = ?
                    AND account_number = ?
                    """,
                    TEST_ACCOUNT_ID,
                    "TEST_CONCURRENCY_001"
            );

            assertEquals(1, updatedRows,
                    "Test account missing in round " + round);

            String transactionId1 =
                    "REPEAT_7000_" + UUID.randomUUID();

            String transactionId2 =
                    "REPEAT_5000_" + UUID.randomUUID();

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            ExecutorService executor = Executors.newFixedThreadPool(2);

            try {
                Future<HttpResponse<String>> withdrawal7000 =
                        executor.submit(() -> {
                            ready.countDown();
                            start.await();
                            return sendWithdrawal(transactionId1, 7000.00);
                        });

                Future<HttpResponse<String>> withdrawal5000 =
                        executor.submit(() -> {
                            ready.countDown();
                            start.await();
                            return sendWithdrawal(transactionId2, 5000.00);
                        });

                assertTrue(ready.await(10, TimeUnit.SECONDS),
                        "Requests did not become ready in round " + round);

                start.countDown();

                HttpResponse<String> response1 =
                        withdrawal7000.get(30, TimeUnit.SECONDS);

                HttpResponse<String> response2 =
                        withdrawal5000.get(30, TimeUnit.SECONDS);

                int status1 = response1.statusCode();
                int status2 = response2.statusCode();

                assertTrue(
                        (status1 == 201 && status2 == 400)
                                || (status1 == 400 && status2 == 201),
                        "Expected exactly one success and one failure in round "
                                + round + ". Got: " + status1 + ", " + status2
                );

                BigDecimal finalBalance = jdbcTemplate.queryForObject(
                        "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                        BigDecimal.class,
                        TEST_ACCOUNT_ID
                );

                assertTrue(finalBalance.compareTo(BigDecimal.ZERO) >= 0,
                        "Negative balance in round " + round);

                assertTrue(
                        finalBalance.compareTo(new BigDecimal("3000.00")) == 0
                                || finalBalance.compareTo(new BigDecimal("5000.00")) == 0,
                        "Unexpected balance in round " + round
                );

                Integer successCount = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM `TRANSACTION`
                        WHERE transaction_id IN (?, ?)
                        AND status = 'SUCCESS'
                        """,
                        Integer.class,
                        transactionId1,
                        transactionId2
                );

                Integer failedCount = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM `TRANSACTION`
                        WHERE transaction_id IN (?, ?)
                        AND status = 'FAILED'
                        """,
                        Integer.class,
                        transactionId1,
                        transactionId2
                );

                assertEquals(1, successCount,
                        "Expected one successful transaction in round " + round);

                assertEquals(1, failedCount,
                        "Expected one failed transaction in round " + round);

                System.out.println(
                        "Round " + round + "/20 PASSED | Final balance: ₹"
                                + finalBalance
                );

            } finally {
                executor.shutdownNow();
            }
        }

        System.out.println("All 20 concurrency rounds passed!");
    }



    private HttpResponse<String> sendWithdrawal(
            String transactionId,
            double amount
    ) throws Exception {

        String requestBody = """
                {
                    "transactionId": "%s",
                    "accountId": 6,
                    "amount": %.2f
                }
                """.formatted(transactionId, amount);

        String credentials = username + ":" + password;

        String basicAuth = Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8)
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://localhost:" + port + "/api/transactions/withdraw"
                ))
                .header("Content-Type", "application/json")
                .header("Authorization", "Basic " + basicAuth)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    @Test
    void shouldReplaySameTransactionWhenRequestsArriveConcurrently()
            throws Exception {

        String transactionId = "IDEMPOTENCY_RACE_" + UUID.randomUUID();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<HttpResponse<String>> request1 =
                    executor.submit(() -> {
                        ready.countDown();
                        start.await();
                        return sendWithdrawal(transactionId, 1000.00);
                    });

            Future<HttpResponse<String>> request2 =
                    executor.submit(() -> {
                        ready.countDown();
                        start.await();
                        return sendWithdrawal(transactionId, 1000.00);
                    });

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            HttpResponse<String> response1 =
                    request1.get(30, TimeUnit.SECONDS);

            HttpResponse<String> response2 =
                    request2.get(30, TimeUnit.SECONDS);

            int status1 = response1.statusCode();
            int status2 = response2.statusCode();

            System.out.println("Duplicate request 1: " + status1);
            System.out.println("Duplicate request 2: " + status2);

            assertTrue(
                    (status1 == 201 && status2 == 200)
                            || (status1 == 200 && status2 == 201),
                    "Expected one CREATED response and one replay response"
            );

            BigDecimal finalBalance = jdbcTemplate.queryForObject(
                    "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                    BigDecimal.class,
                    TEST_ACCOUNT_ID
            );

            assertEquals(
                    0,
                    new BigDecimal("9000.00").compareTo(finalBalance),
                    "Balance should decrease only once"
            );

            Integer transactionCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM `TRANSACTION`
                    WHERE transaction_id = ?
                    """,
                    Integer.class,
                    transactionId
            );

            assertEquals(1, transactionCount,
                    "Only one transaction record should exist");

            System.out.println("Final balance: ₹" + finalBalance);
            System.out.println("Transaction records: " + transactionCount);

        } finally {
            executor.shutdownNow();
        }
    }

}
