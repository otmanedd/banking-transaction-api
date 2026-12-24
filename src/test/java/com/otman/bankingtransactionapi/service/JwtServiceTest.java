
package com.otman.bankingtransactionapi.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String USERNAME = "otman";

    // 32 Bytes: ausreichend für einen HS256-Schlüssel
    private static final String SECRET =
            "MyBankingApiSecretKeyForJwtTest123";

    private static final String DIFFERENT_SECRET =
            "AnotherBankingApiSecretKeyTest1234";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {

        jwtService = new JwtService();

        // Simuliert die Spring-@Value-Injection
        ReflectionTestUtils.setField(
                jwtService,
                "secret",
                SECRET
        );
    }

    // ==========================================
    // 1. GENERATE TOKEN TEST
    // ==========================================

    @Test
    void generateToken_ShouldCreateJwtToken_WhenUsernameIsValid() {

        // Act
        String token = jwtService.generateToken(USERNAME);

        // Assert
        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    // ==========================================
    // 2. EXTRACT USERNAME TEST
    // ==========================================

    @Test
    void extractUsername_ShouldReturnUsername_WhenTokenIsValid() {

        // Arrange
        String token = jwtService.generateToken(USERNAME);

        // Act
        String extractedUsername =
                jwtService.extractUsername(token);

        // Assert
        assertEquals(USERNAME, extractedUsername);
    }

    // ==========================================
    // 3. VALID TOKEN TEST
    // ==========================================

    @Test
    void isTokenValid_ShouldReturnTrue_WhenTokenAndUsernameAreValid() {

        // Arrange
        String token = jwtService.generateToken(USERNAME);

        // Act
        boolean result = jwtService.isTokenValid(
                token,
                USERNAME
        );

        // Assert
        assertTrue(result);
    }

    // ==========================================
    // 4. WRONG USERNAME TEST
    // ==========================================

    @Test
    void isTokenValid_ShouldReturnFalse_WhenUsernameDoesNotMatch() {

        // Arrange
        String token = jwtService.generateToken(USERNAME);

        // Act
        boolean result = jwtService.isTokenValid(
                token,
                "anotherUser"
        );

        // Assert
        assertFalse(result);
    }

    // ==========================================
    // 5. INVALID SIGNATURE TEST
    // ==========================================

    @Test
    void isTokenValid_ShouldReturnFalse_WhenSignatureIsInvalid() {

        // Arrange
        String token = createToken(
                USERNAME,
                DIFFERENT_SECRET,
                new Date(System.currentTimeMillis() + 60_000)
        );

        // Act
        boolean result = jwtService.isTokenValid(
                token,
                USERNAME
        );

        // Assert
        assertFalse(result);
    }

    // ==========================================
    // 6. EXPIRED TOKEN TEST
    // ==========================================

    @Test
    void isTokenValid_ShouldReturnFalse_WhenTokenIsExpired() {

        // Arrange
        long currentTime = System.currentTimeMillis();

        Date issuedAt = new Date(currentTime - 120_000);

        Date expiration = new Date(currentTime - 60_000);

        String token = createToken(
                USERNAME,
                SECRET,
                expiration,
                issuedAt
        );

        // Act
        boolean result = jwtService.isTokenValid(
                token,
                USERNAME
        );

        // Assert
        assertFalse(result);
    }

    // ==========================================
    // HELPER METHOD
    // ==========================================

    private String createToken(
            String username,
            String secret,
            Date expiration
    ) {

        return createToken(
                username,
                secret,
                expiration,
                new Date(System.currentTimeMillis() - 120_000)
        );
    }

    private String createToken(
            String username,
            String secret,
            Date expiration,
            Date issuedAt
    ) {

        SecretKey key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        return Jwts.builder()
                .subject(username)
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(key)
                .compact();
    }
}
