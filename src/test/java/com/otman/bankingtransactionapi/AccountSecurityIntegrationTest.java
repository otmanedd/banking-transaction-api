
package com.otman.bankingtransactionapi;

import com.otman.bankingtransactionapi.entity.Account;
import com.otman.bankingtransactionapi.entity.User;
import com.otman.bankingtransactionapi.repository.AccountRepository;
import com.otman.bankingtransactionapi.repository.BankTransactionRepository;
import com.otman.bankingtransactionapi.repository.UserRepository;
import com.otman.bankingtransactionapi.service.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "jwt.secret=test-secret-key-for-jwt-signing-1234567890"
        }
)
@Import(AccountSecurityIntegrationTest.PostgresTestConfiguration.class)
class AccountSecurityIntegrationTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class PostgresTestConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgresContainer() {
            return new PostgreSQLContainer("postgres:16-alpine");
        }
    }

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankTransactionRepository bankTransactionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {

        // Delete transactions first because they reference accounts
        bankTransactionRepository.deleteAll();

        // Delete accounts after transactions
        accountRepository.deleteAll();

        // Delete users last
        userRepository.deleteAll();

        User alice = userRepository.save(
                new User("alice", passwordEncoder.encode("password123"))
        );

        User bob = userRepository.save(
                new User("bob", passwordEncoder.encode("password456"))
        );

        Account aliceAccount = new Account(
                "DE-ALICE-001",
                "alice",
                new BigDecimal("1000.00")
        );

        aliceAccount.setUser(alice);
        accountRepository.save(aliceAccount);

        Account bobAccount = new Account(
                "DE-BOB-001",
                "bob",
                new BigDecimal("2000.00")
        );

        bobAccount.setUser(bob);
        accountRepository.save(bobAccount);

        aliceToken = jwtService.generateToken("alice");
        bobToken = jwtService.generateToken("bob");
    }

    // ==========================================
    // 1. UNAUTHENTICATED ACCESS
    // ==========================================

    @Test
    void shouldReturn401WhenNoTokenIsProvided() throws Exception {

        HttpResponse<String> response = sendGetRequest(null);

        assertEquals(401, response.statusCode());
    }

    // ==========================================
    // 2. INVALID JWT
    // ==========================================

    @Test
    void shouldReturn401WhenInvalidTokenIsProvided() throws Exception {

        HttpResponse<String> response =
                sendGetRequest("invalid-token");

        assertEquals(401, response.statusCode());
    }

    // ==========================================
    // 3. USER ACCOUNT ISOLATION
    // ==========================================

    @Test
    void shouldOnlyReturnAccountsOwnedByAuthenticatedUser()
            throws Exception {

        HttpResponse<String> aliceResponse =
                sendGetRequest(aliceToken);

        HttpResponse<String> bobResponse =
                sendGetRequest(bobToken);

        assertEquals(200, aliceResponse.statusCode());
        assertEquals(200, bobResponse.statusCode());

        assertTrue(aliceResponse.body().contains("DE-ALICE-001"));
        assertFalse(aliceResponse.body().contains("DE-BOB-001"));

        assertTrue(bobResponse.body().contains("DE-BOB-001"));
        assertFalse(bobResponse.body().contains("DE-ALICE-001"));
    }

    // ==========================================
    // 4. CONCURRENT WITHDRAWALS
    // ==========================================

    @Test
    void shouldPreventOverdraftDuringConcurrentWithdrawals()
            throws Exception {

        Account account = accountRepository
                .findByAccountNumber("DE-ALICE-001")
                .orElseThrow();

        Long accountId = account.getId();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<HttpResponse<String>> firstRequest =
                    executor.submit(() -> {

                        ready.countDown();
                        start.await();

                        return sendWithdrawRequest(
                                accountId,
                                "700.00",
                                aliceToken
                        );
                    });

            Future<HttpResponse<String>> secondRequest =
                    executor.submit(() -> {

                        ready.countDown();
                        start.await();

                        return sendWithdrawRequest(
                                accountId,
                                "700.00",
                                aliceToken
                        );
                    });

            // Wait until both requests are ready
            ready.await();

            // Release both requests simultaneously
            start.countDown();

            HttpResponse<String> firstResponse = firstRequest.get();
            HttpResponse<String> secondResponse = secondRequest.get();

            int successfulRequests = 0;
            int conflictRequests = 0;

            if (firstResponse.statusCode() == 200) {
                successfulRequests++;
            } else if (firstResponse.statusCode() == 409) {
                conflictRequests++;
            }

            if (secondResponse.statusCode() == 200) {
                successfulRequests++;
            } else if (secondResponse.statusCode() == 409) {
                conflictRequests++;
            }

            assertEquals(1, successfulRequests);
            assertEquals(1, conflictRequests);

            Account updatedAccount = accountRepository
                    .findById(accountId)
                    .orElseThrow();

            assertEquals(
                    0,
                    new BigDecimal("300.00")
                            .compareTo(updatedAccount.getBalance())
            );

            assertTrue(
                    updatedAccount.getBalance()
                            .compareTo(BigDecimal.ZERO) >= 0
            );

        } finally {
            executor.shutdownNow();
        }
    }

    // ==========================================
    // HTTP GET HELPER
    // ==========================================

    private HttpResponse<String> sendGetRequest(String token)
            throws Exception {

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://localhost:" + port + "/accounts?page=0&size=10"
                ))
                .GET();

        if (token != null) {
            requestBuilder.header(
                    "Authorization",
                    "Bearer " + token
            );
        }

        return httpClient.send(
                requestBuilder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    // ==========================================
    // HTTP WITHDRAW HELPER
    // ==========================================

    private HttpResponse<String> sendWithdrawRequest(
            Long accountId,
            String amount,
            String token
    ) throws Exception {

        String requestBody = """
                {
                    "accountId": %d,
                    "amount": %s
                }
                """.formatted(accountId, amount);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://localhost:" + port + "/accounts/withdraw"
                ))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }
}
