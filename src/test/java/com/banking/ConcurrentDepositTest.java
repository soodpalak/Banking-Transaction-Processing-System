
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
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConcurrentDepositTest {
    private String testRunPrefix;
    private static final Long TEST_ACCOUNT_ID = 6L;
    private static final String TEST_ACCOUNT_NUMBER = "TEST_CONCURRENCY_001";

    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.security.username}")
    private String username;

    @Value("${app.security.password}")
    private String password;

    @BeforeEach
    void resetDedicatedTestAccount() {
        testRunPrefix = "CD_" +
                UUID.randomUUID().toString().substring(0, 8) + "_";        int updatedRows = jdbcTemplate.update("""
                UPDATE ACCOUNT
                SET balance = 10000.00, status = 'ACTIVE'
                WHERE account_id = ?
                  AND account_number = ?
                """,
                TEST_ACCOUNT_ID,
                TEST_ACCOUNT_NUMBER
        );

        assertEquals(1, updatedRows,
                "Dedicated testing account was not found");
    }

    @Test
    void shouldProcessTenConcurrentDepositsOnSameAccount() throws Exception {

        int numberOfDeposits = 10;
        BigDecimal depositAmount = new BigDecimal("1000.00");

        List<HttpResponse<String>> responses =
                executeConcurrentDeposits(numberOfDeposits, depositAmount, false);

        for (HttpResponse<String> response : responses) {

            if (response.statusCode() != 201) {
                System.out.println("FAILED REQUEST STATUS: "
                        + response.statusCode());

                System.out.println("FAILED REQUEST BODY: "
                        + response.body());
            }
        }

        for (HttpResponse<String> response : responses) {
            assertEquals(201, response.statusCode(),
                    "Every unique deposit should be successful. Response: "
                            + response.body());
        }

        verifyFinalBalance(numberOfDeposits, depositAmount);

        System.out.println("10 concurrent deposits passed");
        System.out.println("Final balance: ₹" + getFinalBalance());
    }

    @Test
    void shouldProcessFiftyConcurrentDepositsOnSameAccount() throws Exception {

        int numberOfDeposits = 50;
        BigDecimal depositAmount = new BigDecimal("100.00");

        List<HttpResponse<String>> responses =
                executeConcurrentDeposits(numberOfDeposits, depositAmount, false);

        for (HttpResponse<String> response : responses) {
            assertEquals(201, response.statusCode(),
                    "Every unique deposit should be successful");
        }

        verifyFinalBalance(numberOfDeposits, depositAmount);

        System.out.println("50 concurrent deposits passed");
        System.out.println("Final balance: ₹" + getFinalBalance());
    }

    @Test
    void shouldApplyConcurrentDuplicateDepositOnlyOnce() throws Exception {

        int numberOfRequests = 10;
        BigDecimal depositAmount = new BigDecimal("1000.00");

        String transactionId = testRunPrefix + "DUP_" + UUID.randomUUID();
        List<HttpResponse<String>> responses =
                executeConcurrentDeposits(
                        numberOfRequests,
                        depositAmount,
                        true,
                        transactionId
                );

        long createdCount = responses.stream()
                .filter(response -> response.statusCode() == 201)
                .count();

        long replayedCount = responses.stream()
                .filter(response -> response.statusCode() == 200)
                .count();

        assertEquals(1, createdCount,
                "Exactly one request should create the deposit");

        assertEquals(numberOfRequests - 1, replayedCount,
                "Remaining requests should replay the existing transaction");

        verifyFinalBalance(1, depositAmount);

        Integer transactionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM `TRANSACTION` WHERE transaction_id = ?",
                Integer.class,
                transactionId
        );

        assertEquals(1, transactionCount,
                "Only one transaction record should exist");

        System.out.println("Concurrent duplicate deposit test passed");
        System.out.println("Created requests: " + createdCount);
        System.out.println("Replayed requests: " + replayedCount);
        System.out.println("Final balance: ₹" + getFinalBalance());
    }

    private List<HttpResponse<String>> executeConcurrentDeposits(
            int numberOfRequests,
            BigDecimal amount,
            boolean sameTransactionId
    ) throws Exception {

        return executeConcurrentDeposits(
                numberOfRequests,
                amount,
                sameTransactionId,
                null
        );
    }

    private List<HttpResponse<String>> executeConcurrentDeposits(
            int numberOfRequests,
            BigDecimal amount,
            boolean sameTransactionId,
            String sharedTransactionId
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfRequests);

        CountDownLatch ready = new CountDownLatch(numberOfRequests);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<HttpResponse<String>>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < numberOfRequests; i++) {

                final int requestNumber = i;

                Callable<HttpResponse<String>> task = () -> {

                    String transactionId = sameTransactionId
                            ? sharedTransactionId
                            : testRunPrefix + UUID.randomUUID();

                    ready.countDown();
                    start.await();

                    return sendDeposit(transactionId, amount);
                };

                futures.add(executor.submit(task));
            }

            assertTrue(ready.await(30, TimeUnit.SECONDS),
                    "All requests should be ready before starting");

            start.countDown();

            List<HttpResponse<String>> responses = new ArrayList<>();

            for (Future<HttpResponse<String>> future : futures) {
                responses.add(future.get(90, TimeUnit.SECONDS));
            }

            return responses;

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    private HttpResponse<String> sendDeposit(
            String transactionId,
            BigDecimal amount
    ) throws Exception {

        String requestBody = """
                {
                    "transactionId": "%s",
                    "accountId": %d,
                    "amount": %s
                }
                """.formatted(
                transactionId,
                TEST_ACCOUNT_ID,
                amount.toPlainString()
        );

        String credentials = username + ":" + password;

        String authorization = "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://localhost:" + port + "/api/transactions/deposit"
                ))
                .header("Content-Type", "application/json")
                .header("Authorization", authorization)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        return HTTP_CLIENT.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private void verifyFinalBalance(
            int successfulDeposits,
            BigDecimal amount
    ) {

        BigDecimal expectedBalance = new BigDecimal("10000.00")
                .add(amount.multiply(BigDecimal.valueOf(successfulDeposits)));

        BigDecimal actualBalance = getFinalBalance();

        assertEquals(0, expectedBalance.compareTo(actualBalance),
                "Final balance should include every successful deposit");

        Integer transactionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM `TRANSACTION`
                WHERE destination_account_id = ?
                  AND type = 'DEPOSIT'
                  AND transaction_id LIKE ?
                """,
                Integer.class,
                TEST_ACCOUNT_ID,
                testRunPrefix + "%"
        );

        assertEquals(successfulDeposits, transactionCount,
                "Every unique deposit should have exactly one transaction record");
    }

    private BigDecimal getFinalBalance() {

        return jdbcTemplate.queryForObject(
                "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                BigDecimal.class,
                TEST_ACCOUNT_ID
        );
    }
}

