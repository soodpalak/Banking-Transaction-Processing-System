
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConcurrentTransferTest {

    private static final long ACCOUNT_A_ID = 6L;
    private static final long ACCOUNT_B_ID = 7L;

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
    void resetDedicatedTestAccounts() {

        jdbcTemplate.update(
                """
                UPDATE ACCOUNT
                SET balance = ?, status = 'ACTIVE'
                WHERE account_id IN (?, ?)
                """,
                INITIAL_BALANCE,
                ACCOUNT_A_ID,
                ACCOUNT_B_ID
        );

        testRunPrefix = "CT_" +
                UUID.randomUUID().toString().substring(0, 8) + "_";
    }

    @Test
    void shouldProcessTenConcurrentTransfersBetweenSameAccounts()
            throws Exception {

        int numberOfRequests = 10;
        BigDecimal transferAmount = new BigDecimal("100.00");

        List<HttpResponse<String>> responses =
                executeConcurrentTransfers(
                        numberOfRequests,
                        transferAmount,
                        false
                );

        assertAllSuccessful(responses, numberOfRequests);

        verifyBalances(
                new BigDecimal("9000.00"),
                new BigDecimal("11000.00")
        );

        verifyTransferCount(numberOfRequests, false);

        System.out.println("10 concurrent transfers passed");
        System.out.println("Account A balance: ₹" + getBalance(ACCOUNT_A_ID));
        System.out.println("Account B balance: ₹" + getBalance(ACCOUNT_B_ID));
    }

    @Test
    void shouldProcessFiftyConcurrentTransfersBetweenSameAccounts()
            throws Exception {

        int numberOfRequests = 50;
        BigDecimal transferAmount = new BigDecimal("100.00");

        List<HttpResponse<String>> responses =
                executeConcurrentTransfers(
                        numberOfRequests,
                        transferAmount,
                        false
                );

        assertAllSuccessful(responses, numberOfRequests);

        verifyBalances(
                new BigDecimal("5000.00"),
                new BigDecimal("15000.00")
        );

        verifyTransferCount(numberOfRequests, false);

        System.out.println("50 concurrent transfers passed");
        System.out.println("Account A balance: ₹" + getBalance(ACCOUNT_A_ID));
        System.out.println("Account B balance: ₹" + getBalance(ACCOUNT_B_ID));
    }

    @Test
    void shouldProcessOppositeDirectionTransfersWithoutDeadlock()
            throws Exception {

        int numberOfRequests = 20;
        BigDecimal transferAmount = new BigDecimal("100.00");

        List<HttpResponse<String>> responses =
                executeConcurrentTransfers(
                        numberOfRequests,
                        transferAmount,
                        true
                );

        assertAllSuccessful(responses, numberOfRequests);

        verifyBalances(
                INITIAL_BALANCE,
                INITIAL_BALANCE
        );

        verifyTransferCount(numberOfRequests, true);

        System.out.println("Opposite direction transfers passed");
        System.out.println("Account A balance: ₹" + getBalance(ACCOUNT_A_ID));
        System.out.println("Account B balance: ₹" + getBalance(ACCOUNT_B_ID));
    }

    private List<HttpResponse<String>> executeConcurrentTransfers(
            int numberOfRequests,
            BigDecimal amount,
            boolean oppositeDirections
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfRequests);

        CountDownLatch ready = new CountDownLatch(numberOfRequests);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<HttpResponse<String>>> futures =
                    new ArrayList<>();

            for (int i = 0; i < numberOfRequests; i++) {

                String transactionId =
                        testRunPrefix + UUID.randomUUID();

                long sourceAccountId = ACCOUNT_A_ID;
                long destinationAccountId = ACCOUNT_B_ID;

                if (oppositeDirections && i % 2 != 0) {
                    sourceAccountId = ACCOUNT_B_ID;
                    destinationAccountId = ACCOUNT_A_ID;
                }

                final long sourceId = sourceAccountId;
                final long destinationId = destinationAccountId;

                futures.add(executor.submit(() -> {

                    ready.countDown();
                    start.await();

                    return sendTransferRequest(
                            transactionId,
                            sourceId,
                            destinationId,
                            amount
                    );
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

    private HttpResponse<String> sendTransferRequest(
            String transactionId,
            long sourceAccountId,
            long destinationAccountId,
            BigDecimal amount
    ) throws Exception {

        String requestBody = """
                {
                    "transactionId": "%s",
                    "sourceAccountId": %d,
                    "destinationAccountId": %d,
                    "amount": %s
                }
                """.formatted(
                transactionId,
                sourceAccountId,
                destinationAccountId,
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
                                "/api/transactions/transfer"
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

    private void assertAllSuccessful(
            List<HttpResponse<String>> responses,
            int expectedCount
    ) {

        long successfulCount = responses.stream()
                .filter(response -> response.statusCode() == 201)
                .count();

        assertEquals(expectedCount, successfulCount,
                "All transfers should be successful");

        assertEquals(0, responses.stream()
                        .filter(response -> response.statusCode() != 201)
                        .count(),
                "Unexpected HTTP response received");
    }

    private void verifyBalances(
            BigDecimal expectedA,
            BigDecimal expectedB
    ) {

        assertEquals(expectedA, getBalance(ACCOUNT_A_ID),
                "Account A balance is incorrect");

        assertEquals(expectedB, getBalance(ACCOUNT_B_ID),
                "Account B balance is incorrect");
    }

    private BigDecimal getBalance(long accountId) {

        return jdbcTemplate.queryForObject(
                "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                BigDecimal.class,
                accountId
        );
    }

    private void verifyTransferCount(
            int expectedCount,
            boolean oppositeDirections
    ) {

        String sql;

        if (oppositeDirections) {
            sql = """
                    SELECT COUNT(*)
                    FROM `TRANSACTION`
                    WHERE type = 'TRANSFER'
                      AND transaction_id LIKE ?
                      AND (
                          (source_account_id = ? AND destination_account_id = ?)
                          OR
                          (source_account_id = ? AND destination_account_id = ?)
                      )
                    """;
        } else {
            sql = """
                    SELECT COUNT(*)
                    FROM `TRANSACTION`
                    WHERE type = 'TRANSFER'
                      AND transaction_id LIKE ?
                      AND source_account_id = ?
                      AND destination_account_id = ?
                    """;
        }

        Integer transactionCount;

        if (oppositeDirections) {
            transactionCount = jdbcTemplate.queryForObject(
                    sql,
                    Integer.class,
                    testRunPrefix + "%",
                    ACCOUNT_A_ID,
                    ACCOUNT_B_ID,
                    ACCOUNT_B_ID,
                    ACCOUNT_A_ID
            );
        } else {
            transactionCount = jdbcTemplate.queryForObject(
                    sql,
                    Integer.class,
                    testRunPrefix + "%",
                    ACCOUNT_A_ID,
                    ACCOUNT_B_ID
            );
        }

        assertEquals(expectedCount, transactionCount,
                "Every transfer should have exactly one transaction record");
    }
}
