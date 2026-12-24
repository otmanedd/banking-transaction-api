
package com.otman.bankingtransactionapi;

import com.otman.bankingtransactionapi.dto.LoginRequest;
import com.otman.bankingtransactionapi.dto.RegisterRequest;
import com.otman.bankingtransactionapi.entity.User;
import com.otman.bankingtransactionapi.repository.UserRepository;
import com.otman.bankingtransactionapi.service.AuthService;
import com.otman.bankingtransactionapi.service.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String USERNAME = "otman";
    private static final String RAW_PASSWORD = "password123";
    private static final String ENCODED_PASSWORD = "encodedPassword";
    private static final String JWT_TOKEN = "test.jwt.token";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setUsername(USERNAME);
        registerRequest.setPassword(RAW_PASSWORD);

        loginRequest = new LoginRequest();
        loginRequest.setUsername(USERNAME);
        loginRequest.setPassword(RAW_PASSWORD);
    }

    // ==========================================
    // 1. REGISTRATION TESTS
    // ==========================================

    @Test
    void register_ShouldCreateUser_WhenUsernameIsUnique() {

        // Arrange
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        // Act
        String result = authService.register(registerRequest);

        // Assert
        assertEquals("User registered successfully", result);

        verify(userRepository).findByUsername(USERNAME);
        verify(passwordEncoder).encode(RAW_PASSWORD);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_ShouldSaveEncodedPassword_NotPlainText() {

        // Arrange
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        // Act
        authService.register(registerRequest);

        // Assert
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(USERNAME, savedUser.getUsername());
        assertEquals(ENCODED_PASSWORD, savedUser.getPassword());
        assertNotEquals(RAW_PASSWORD, savedUser.getPassword());
    }

    @Test
    void register_ShouldThrowException_WhenUsernameAlreadyExists() {

        // Arrange
        User existingUser = new User(USERNAME, ENCODED_PASSWORD);

        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(existingUser));

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(registerRequest)
        );

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    // ==========================================
    // 2. LOGIN TESTS
    // ==========================================

    @Test
    void login_ShouldReturnJwtToken_WhenCredentialsAreValid() {

        // Arrange
        User existingUser = new User(USERNAME, ENCODED_PASSWORD);

        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(existingUser));

        when(passwordEncoder.matches(
                RAW_PASSWORD,
                ENCODED_PASSWORD
        )).thenReturn(true);

        when(jwtService.generateToken(USERNAME))
                .thenReturn(JWT_TOKEN);

        // Act
        String result = authService.login(loginRequest);

        // Assert
        assertEquals(JWT_TOKEN, result);

        verify(userRepository).findByUsername(USERNAME);

        verify(passwordEncoder).matches(
                RAW_PASSWORD,
                ENCODED_PASSWORD
        );

        verify(jwtService).generateToken(USERNAME);
    }

    @Test
    void login_ShouldThrowException_WhenPasswordIsIncorrect() {

        // Arrange
        User existingUser = new User(USERNAME, ENCODED_PASSWORD);

        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(existingUser));

        when(passwordEncoder.matches(
                RAW_PASSWORD,
                ENCODED_PASSWORD
        )).thenReturn(false);

        // Act & Assert
        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(loginRequest)
        );

        verify(jwtService, never()).generateToken(anyString());
    }

    @Test
    void login_ShouldThrowException_WhenUserDoesNotExist() {

        // Arrange
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(loginRequest)
        );

        verify(passwordEncoder, never()).matches(
                anyString(),
                anyString()
        );

        verify(jwtService, never()).generateToken(anyString());
    }
}
