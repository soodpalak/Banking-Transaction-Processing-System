package com.banking;

import com.banking.entity.BankTransaction;
import com.banking.repository.BankTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TransactionRollbackTest {

    private static final Long TEST_ACCOUNT_ID = 6L;

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private BankTransactionRepository bankTransactionRepository;

    @Value("${app.security.username}")
    private String username;

    @Value("${app.security.password}")
    private String password;

    @BeforeEach
    void resetDedicatedTestAccount() {

        reset(bankTransactionRepository);

        int updatedRows = jdbcTemplate.update("""
                UPDATE ACCOUNT
                SET balance = 10000.00, status = 'ACTIVE'
                WHERE account_id = ?
                  AND account_number = ?
                """,
                TEST_ACCOUNT_ID,
                "TEST_CONCURRENCY_001"
        );

        assertEquals(1, updatedRows,
                "Dedicated test account was not found");
    }

    @Test
    void shouldRollbackDatabaseChangesWhenExceptionOccursAfterFlush()
            throws Exception {

        String transactionId = "ROLLBACK_" + UUID.randomUUID();

        // Throw an exception AFTER the real transaction has been flushed.
        doAnswer(invocation -> {
            invocation.callRealMethod();

            throw new RuntimeException("FORCED_ROLLBACK_TEST");
        }).when(bankTransactionRepository).saveAndFlush(
                argThat((BankTransaction transaction) ->
                        transactionId.equals(transaction.getTransactionId()))
        );

        String requestBody = """
                {
                    "transactionId": "%s",
                    "accountId": %d,
                    "amount": 1000.00
                }
                """.formatted(transactionId, TEST_ACCOUNT_ID);

        String credentials = username + ":" + password;

        String authorization = "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port
                        + "/api/transactions/withdraw"))
                .header("Content-Type", "application/json")
                .header("Authorization", authorization)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        // The forced exception should produce a server error.
        assertEquals(500, response.statusCode(),
                "Forced exception should result in HTTP 500");

        // The account balance must be restored to its original value.
        BigDecimal finalBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM ACCOUNT WHERE account_id = ?",
                BigDecimal.class,
                TEST_ACCOUNT_ID
        );

        assertEquals(0, new BigDecimal("10000.00").compareTo(finalBalance),
                "Account balance must rollback");

        // The transaction record must also be rolled back.
        Integer transactionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM `TRANSACTION` WHERE transaction_id = ?",
                Integer.class,
                transactionId
        );

        assertEquals(0, transactionCount,
                "Transaction record must rollback");

        // No success audit should remain.
        Integer auditCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM TRANSACTION_AUDIT WHERE transaction_id = ?",
                Integer.class,
                transactionId
        );

        assertEquals(0, auditCount,
                "Audit record must rollback");

        System.out.println("Mid-operation rollback test passed");
        System.out.println("HTTP Status: " + response.statusCode());
        System.out.println("Final balance: ₹" + finalBalance);
        System.out.println("Transaction records: " + transactionCount);
        System.out.println("Audit records: " + auditCount);
    }
}
