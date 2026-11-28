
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
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConcurrentWithdrawalTest {

    private static final long TEST_ACCOUNT_ID = 6L;

    private static final BigDecimal INITIAL_BALANCE =
            new BigDecimal("10000.00");

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.security.username}")
    private String username;

    @Value("${app.security.password}")
    private String password;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private String testRunPrefix;

    @BeforeEach
    void resetDedicatedTestAccount() {

        jdbcTemplate.update(
                """
                UPDATE ACCOUNT
                SET balance = ?, status = 'ACTIVE'
                WHERE account_id = ?
                """,
                INITIAL_BALANCE,
                TEST_ACCOUNT_ID
        );

        testRunPrefix = "CW_" +
                UUID.randomUUID().toString().substring(0, 8) + "_";
    }

    @Test
    void shouldProcessTenConcurrentWithdrawalsOnSameAccount()
            throws Exception {

        int numberOfRequests = 10;
        BigDecimal withdrawalAmount = new BigDecimal("500.00");

        List<HttpResponse<String>> responses =
                executeConcurrentWithdrawals(
                        numberOfRequests,
                        withdrawalAmount
                );

        long successfulCount = responses.stream()
                .filter(response -> response.statusCode() == 201)
                .count();

        assertEquals(numberOfRequests, successfulCount,
                "All 10 withdrawals should succeed");

        verifyFinalBalance(new BigDecimal("5000.00"), numberOfRequests);

        System.out.println("10 concurrent withdrawals passed");
        System.out.println("Final balance: ₹" + getFinalBalance());
    }

    @Test
    void shouldProcessFiftyConcurrentWithdrawalsOnSameAccount()
            throws Exception {

        int numberOfRequests = 50;
        BigDecimal withdrawalAmount = new BigDecimal("100.00");

        List<HttpResponse<String>> responses =
                executeConcurrentWithdrawals(
                        numberOfRequests,
                        withdrawalAmount
                );

        long successfulCount = responses.stream()
                .filter(response -> response.statusCode() == 201)
                .count();

        assertEquals(numberOfRequests, successfulCount,
                "All 50 withdrawals should succeed");

        verifyFinalBalance(new BigDecimal("5000.00"), numberOfRequests);

        System.out.println("50 concurrent withdrawals passed");
        System.out.println("Final balance: ₹" + getFinalBalance());
    }

    @Test
    void shouldPreventNegativeBalanceDuringConcurrentWithdrawals()
            throws Exception {

        int numberOfRequests = 10;
        BigDecimal withdrawalAmount = new BigDecimal("1500.00");

        List<HttpResponse<String>> responses =
                executeConcurrentWithdrawals(
                        numberOfRequests,
                        withdrawalAmount
                );

        long successfulCount = responses.stream()
                .filter(response -> response.statusCode() == 201)
                .count();

        long failedCount = responses.stream()
                .filter(response -> response.statusCode() == 400)
                .count();

        assertEquals(6, successfulCount,
                "Only 6 withdrawals should succeed");

        assertEquals(4, failedCount,
                "Remaining 4 withdrawals should fail");

        assertEquals(0, responses.stream()
                        .filter(response ->
                                response.statusCode() != 201
                                        && response.statusCode() != 400)
                        .count(),
                "Unexpected HTTP response status received");

        assertEquals(new BigDecimal("1000.00"), getFinalBalance(),
                "Account balance should never become negative");

        System.out.println("Concurrent insufficient balance test passed");
        System.out.println("Successful withdrawals: " + successfulCount);
        System.out.println("Failed withdrawals: " + failedCount);
        System.out.println("Final balance: ₹" + getFinalBalance());
    }

    private List<HttpResponse<String>> executeConcurrentWithdrawals(
            int numberOfRequests,
            BigDecimal amount
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfRequests);

        CountDownLatch ready = new CountDownLatch(numberOfRequests);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<HttpResponse<String>>> futures =
                    new java.util.ArrayList<>();

            for (int i = 0; i < numberOfRequests; i++) {

                String transactionId =
                        testRunPrefix + UUID.randomUUID();

                futures.add(executor.submit(() -> {

                    ready.countDown();
                    start.await();

                    return sendWithdrawalRequest(transactionId, amount);
                }));
            }

            ready.await();
            start.countDown();

            return futures.stream()
                    .map(future -> {
                        try {
                            return future.get();
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    })
                    .toList();

        } finally {
            executor.shutdown();
        }
    }

    private HttpResponse<String> sendWithdrawalRequest(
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

        String encodedCredentials = Base64.getEncoder()
                .encodeToString(
                        credentials.getBytes(StandardCharsets.UTF_8)
                );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://localhost:" + port +
                                "/api/transactions/withdraw"
                ))
                .header("Content-Type", "application/json")
                .header("Authorization", "Basic " + encodedCredentials)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private void verifyFinalBalance(
            BigDecimal expectedBalance,
            int expectedTransactionCount
    ) {

        assertEquals(expectedBalance, getFinalBalance(),
                "Final account balance is incorrect");

        Integer transactionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM `TRANSACTION`
                WHERE source_account_id = ?
                  AND type = 'WITHDRAWAL'
                  AND transaction_id LIKE ?
                """,
                Integer.class,
                TEST_ACCOUNT_ID,
                testRunPrefix + "%"
        );

        assertEquals(expectedTransactionCount, transactionCount,
                "Every withdrawal should have exactly one transaction record");
    }

    private BigDecimal getFinalBalance() {

        return jdbcTemplate.queryForObject(
                "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                BigDecimal.class,
                TEST_ACCOUNT_ID
        );
    }
}

