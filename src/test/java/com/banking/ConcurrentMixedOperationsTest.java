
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
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConcurrentMixedOperationsTest {

    private static final long ACCOUNT_A_ID = 6L;
    private static final long ACCOUNT_B_ID = 7L;

    private static final String THIRD_ACCOUNT_NUMBER = "TEST_MIXED_003";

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

    private long accountCId;
    private String testRunPrefix;

    @BeforeEach
    void resetDedicatedTestAccounts() {

        // Create the third dedicated test account if it does not exist.
        jdbcTemplate.update(
                """
                INSERT IGNORE INTO ACCOUNT
                (customer_id, account_number, balance, status)
                VALUES (1, ?, ?, 'ACTIVE')
                """,
                THIRD_ACCOUNT_NUMBER,
                INITIAL_BALANCE
        );

        // Find the third account ID.
        accountCId = jdbcTemplate.queryForObject(
                "SELECT account_id FROM ACCOUNT WHERE account_number = ?",
                Long.class,
                THIRD_ACCOUNT_NUMBER
        );

        // Reset only our three dedicated test accounts.
        jdbcTemplate.update(
                """
                UPDATE ACCOUNT
                SET balance = ?, status = 'ACTIVE'
                WHERE account_id IN (?, ?, ?)
                """,
                INITIAL_BALANCE,
                ACCOUNT_A_ID,
                ACCOUNT_B_ID,
                accountCId
        );

        testRunPrefix = "CM_" +
                UUID.randomUUID().toString().substring(0, 8) + "_";
    }

    // TEST 1:
    // A -> B and B -> C transfers execute simultaneously.

    @Test
    void shouldProcessChainedTransfersConcurrently() throws Exception {

        BigDecimal amount = new BigDecimal("1000.00");

        List<HttpResponse<String>> responses = executeTogether(
                () -> sendTransfer(
                        testRunPrefix + "CHAIN_AB",
                        ACCOUNT_A_ID,
                        ACCOUNT_B_ID,
                        amount
                ),
                () -> sendTransfer(
                        testRunPrefix + "CHAIN_BC",
                        ACCOUNT_B_ID,
                        accountCId,
                        amount
                )
        );

        assertBothSuccessful(responses);

        verifyBalance(ACCOUNT_A_ID, new BigDecimal("9000.00"));
        verifyBalance(ACCOUNT_B_ID, new BigDecimal("10000.00"));
        verifyBalance(accountCId, new BigDecimal("11000.00"));

        verifyTransactionCount(2);

        System.out.println("Chained concurrent transfers passed");
    }

    // TEST 2:
    // A -> B transfer and deposit into A execute simultaneously.

    @Test
    void shouldProcessTransferAndDepositOnSameAccountConcurrently()
            throws Exception {

        List<HttpResponse<String>> responses = executeTogether(
                () -> sendTransfer(
                        testRunPrefix + "TRANSFER",
                        ACCOUNT_A_ID,
                        ACCOUNT_B_ID,
                        new BigDecimal("2000.00")
                ),
                () -> sendDeposit(
                        testRunPrefix + "DEPOSIT",
                        ACCOUNT_A_ID,
                        new BigDecimal("3000.00")
                )
        );

        assertBothSuccessful(responses);

        verifyBalance(ACCOUNT_A_ID, new BigDecimal("11000.00"));
        verifyBalance(ACCOUNT_B_ID, new BigDecimal("12000.00"));

        verifyTransactionCount(2);

        System.out.println("Concurrent transfer and deposit passed");
    }

    // TEST 3:
    // A -> B transfer and withdrawal from A execute simultaneously.

    @Test
    void shouldProcessTransferAndWithdrawalOnSameAccountConcurrently()
            throws Exception {

        List<HttpResponse<String>> responses = executeTogether(
                () -> sendTransfer(
                        testRunPrefix + "TRANSFER",
                        ACCOUNT_A_ID,
                        ACCOUNT_B_ID,
                        new BigDecimal("4000.00")
                ),
                () -> sendWithdrawal(
                        testRunPrefix + "WITHDRAW",
                        ACCOUNT_A_ID,
                        new BigDecimal("3000.00")
                )
        );

        assertBothSuccessful(responses);

        verifyBalance(ACCOUNT_A_ID, new BigDecimal("3000.00"));
        verifyBalance(ACCOUNT_B_ID, new BigDecimal("14000.00"));

        verifyTransactionCount(2);

        System.out.println("Concurrent transfer and withdrawal passed");
    }

    // Runs two HTTP requests at approximately the same time.

    private List<HttpResponse<String>> executeTogether(
            Callable<HttpResponse<String>> first,
            Callable<HttpResponse<String>> second
    ) throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<HttpResponse<String>>> futures = new ArrayList<>();

            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                return first.call();
            }));

            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                return second.call();
            }));

            ready.await();
            start.countDown();

            return List.of(
                    futures.get(0).get(),
                    futures.get(1).get()
            );

        } finally {
            executor.shutdown();
        }
    }

    private HttpResponse<String> sendTransfer(
            String transactionId,
            long sourceAccountId,
            long destinationAccountId,
            BigDecimal amount
    ) throws Exception {

        String body = """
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

        return sendRequest("/api/transactions/transfer", body);
    }

    private HttpResponse<String> sendDeposit(
            String transactionId,
            long accountId,
            BigDecimal amount
    ) throws Exception {

        String body = """
                {
                    "transactionId": "%s",
                    "accountId": %d,
                    "amount": %s
                }
                """.formatted(
                transactionId,
                accountId,
                amount.toPlainString()
        );

        return sendRequest("/api/transactions/deposit", body);
    }

    private HttpResponse<String> sendWithdrawal(
            String transactionId,
            long accountId,
            BigDecimal amount
    ) throws Exception {

        String body = """
                {
                    "transactionId": "%s",
                    "accountId": %d,
                    "amount": %s
                }
                """.formatted(
                transactionId,
                accountId,
                amount.toPlainString()
        );

        return sendRequest("/api/transactions/withdraw", body);
    }

    private HttpResponse<String> sendRequest(
            String endpoint,
            String body
    ) throws Exception {

        String credentials = username + ":" + password;

        String encodedCredentials = Base64.getEncoder()
                .encodeToString(
                        credentials.getBytes(StandardCharsets.UTF_8)
                );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://localhost:" + port + endpoint
                ))
                .header("Content-Type", "application/json")
                .header("Authorization", "Basic " + encodedCredentials)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private void assertBothSuccessful(
            List<HttpResponse<String>> responses
    ) {

        for (HttpResponse<String> response : responses) {
            assertEquals(
                    201,
                    response.statusCode(),
                    "Transaction failed. Response: " + response.body()
            );
        }
    }

    private void verifyBalance(
            long accountId,
            BigDecimal expectedBalance
    ) {

        BigDecimal actualBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                BigDecimal.class,
                accountId
        );

        assertEquals(
                0,
                expectedBalance.compareTo(actualBalance),
                "Incorrect balance for account ID: " + accountId
        );
    }

    private void verifyTransactionCount(int expectedCount) {

        Integer actualCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM `TRANSACTION`
                WHERE transaction_id LIKE ?
                """,
                Integer.class,
                testRunPrefix + "%"
        );

        assertEquals(
                expectedCount,
                actualCount,
                "Unexpected number of transaction records"
        );
    }
}

