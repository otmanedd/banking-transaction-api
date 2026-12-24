
package com.otman.bankingtransactionapi;

import com.otman.bankingtransactionapi.config.JwtAuthenticationFilter;
import com.otman.bankingtransactionapi.controller.AuthController;
import com.otman.bankingtransactionapi.service.AuthService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = AuthController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class
        )
)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    // ==========================================
    // 1. REGISTER SUCCESSFUL
    // ==========================================

    @Test
    void register_ShouldReturnSuccess_WhenRequestIsValid()
            throws Exception {

        when(authService.register(any()))
                .thenReturn("User registered successfully");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "otman",
                                    "password": "password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "User registered successfully"
                ));

        verify(authService).register(any());
    }

    // ==========================================
    // 2. REGISTER VALIDATION
    // ==========================================

    @Test
    void register_ShouldReturnBadRequest_WhenUsernameIsTooShort()
            throws Exception {

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "ab",
                                    "password": "password123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(authService);
    }

    // ==========================================
    // 3. DUPLICATE USERNAME
    // ==========================================

    @Test
    void register_ShouldReturnBadRequest_WhenUsernameAlreadyExists()
            throws Exception {

        when(authService.register(any()))
                .thenThrow(new IllegalArgumentException(
                        "Username already exists"
                ));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "otman",
                                    "password": "password123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Username already exists"));

        verify(authService).register(any());
    }

    // ==========================================
    // 4. LOGIN SUCCESSFUL
    // ==========================================

    @Test
    void login_ShouldReturnJwtToken_WhenCredentialsAreValid()
            throws Exception {

        String token = "test.jwt.token";

        when(authService.login(any()))
                .thenReturn(token);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "otman",
                                    "password": "password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string(token));

        verify(authService).login(any());
    }

    // ==========================================
    // 5. LOGIN WITH WRONG CREDENTIALS
    // ==========================================

    @Test
    void login_ShouldReturnUnauthorized_WhenCredentialsAreInvalid()
            throws Exception {

        when(authService.login(any()))
                .thenThrow(new BadCredentialsException(
                        "Invalid username or password"
                ));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "otman",
                                    "password": "wrongPassword"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error")
                        .value("Invalid username or password"));

        verify(authService).login(any());
    }

    // ==========================================
    // 6. LOGIN VALIDATION
    // ==========================================

    @Test
    void login_ShouldReturnBadRequest_WhenFieldsAreEmpty()
            throws Exception {

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "",
                                    "password": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(authService);
    }
}
