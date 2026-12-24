
package com.otman.bankingtransactionapi;

import com.otman.bankingtransactionapi.config.JwtAuthenticationFilter;
import com.otman.bankingtransactionapi.controller.AccountController;
import com.otman.bankingtransactionapi.dto.AccountResponse;
import com.otman.bankingtransactionapi.dto.CreateAccountRequest;
import com.otman.bankingtransactionapi.dto.TransactionResponse;
import com.otman.bankingtransactionapi.enums.TransactionType;
import com.otman.bankingtransactionapi.service.AccountService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = AccountController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class
        )
)
@AutoConfigureMockMvc(addFilters = false)
class AccountControllerTest {

    private static final String USERNAME = "otman";

    private static final Principal PRINCIPAL = () -> USERNAME;

    @Autowired
    private MockMvc mockMvc;

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private AccountService accountService;

    private AccountResponse createAccountResponse() {
        return new AccountResponse(
                1L,
                "TR1001",
                USERNAME,
                new BigDecimal("1000.00"),
                LocalDateTime.of(2026, 12, 20, 12, 0)
        );
    }

    // ==========================================
    // 1. CREATE ACCOUNT
    // ==========================================

    @Test
    void createAccount_ShouldReturnAccount_WhenRequestIsValid()
            throws Exception {

        AccountResponse response = createAccountResponse();

        when(accountService.createAccount(
                any(CreateAccountRequest.class),
                eq(USERNAME)
        )).thenReturn(response);

        mockMvc.perform(post("/accounts")
                        .principal(PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "accountNumber": "TR1001",
                                    "ownerName": "Otman",
                                    "balance": 1000.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.accountNumber").value("TR1001"))
                .andExpect(jsonPath("$.ownerName").value(USERNAME))
                .andExpect(jsonPath("$.balance").value(1000.00));

        verify(accountService).createAccount(
                any(CreateAccountRequest.class),
                eq(USERNAME)
        );
    }

    // ==========================================
    // 2. GET ALL ACCOUNTS
    // ==========================================

    @Test
    void getAllAccounts_ShouldReturnAccounts_WhenUserIsProvided()
            throws Exception {

        AccountResponse response = createAccountResponse();

        when(accountService.getAllAccounts(0, 10, USERNAME))
                .thenReturn(new PageImpl<>(List.of(response)));

        mockMvc.perform(get("/accounts")
                        .principal(PRINCIPAL)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].accountNumber")
                        .value("TR1001"))
                .andExpect(jsonPath("$.content[0].balance")
                        .value(1000.00))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(accountService).getAllAccounts(0, 10, USERNAME);
    }

    // ==========================================
    // 3. GET ACCOUNT BY ID
    // ==========================================

    @Test
    void getAccountById_ShouldReturnAccount_WhenAccountExists()
            throws Exception {

        when(accountService.getAccountById(1L, USERNAME))
                .thenReturn(createAccountResponse());

        mockMvc.perform(get("/accounts/1")
                        .principal(PRINCIPAL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("TR1001"))
                .andExpect(jsonPath("$.ownerName").value(USERNAME))
                .andExpect(jsonPath("$.balance").value(1000.00));

        verify(accountService).getAccountById(1L, USERNAME);
    }

    // ==========================================
    // 4. DEPOSIT
    // ==========================================

    @Test
    void deposit_ShouldReturnUpdatedAccount_WhenRequestIsValid()
            throws Exception {

        when(accountService.deposit(any(), eq(USERNAME)))
                .thenReturn(createAccountResponse());

        mockMvc.perform(post("/accounts/deposit")
                        .principal(PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "accountId": 1,
                                    "amount": 500.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("TR1001"))
                .andExpect(jsonPath("$.balance").value(1000.00));

        verify(accountService).deposit(any(), eq(USERNAME));
    }

    // ==========================================
    // 5. WITHDRAW
    // ==========================================

    @Test
    void withdraw_ShouldReturnUpdatedAccount_WhenRequestIsValid()
            throws Exception {

        when(accountService.withdraw(any(), eq(USERNAME)))
                .thenReturn(createAccountResponse());

        mockMvc.perform(post("/accounts/withdraw")
                        .principal(PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "accountId": 1,
                                    "amount": 300.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("TR1001"))
                .andExpect(jsonPath("$.balance").value(1000.00));

        verify(accountService).withdraw(any(), eq(USERNAME));
    }

    // ==========================================
    // 6. TRANSFER
    // ==========================================

    @Test
    void transfer_ShouldReturnSuccessMessage_WhenRequestIsValid()
            throws Exception {

        when(accountService.transfer(any(), eq(USERNAME)))
                .thenReturn("Transfer successful");

        mockMvc.perform(post("/accounts/transfer")
                        .principal(PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fromAccountId": 1,
                                    "toAccountId": 2,
                                    "amount": 400.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string("Transfer successful"));

        verify(accountService).transfer(any(), eq(USERNAME));
    }

    // ==========================================
    // 7. VALIDATION - ZERO DEPOSIT
    // ==========================================

    @Test
    void deposit_ShouldReturnBadRequest_WhenAmountIsZero()
            throws Exception {

        mockMvc.perform(post("/accounts/deposit")
                        .principal(PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "accountId": 1,
                                    "amount": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(accountService);
    }

    // ==========================================
    // 8. VALIDATION - MISSING ACCOUNT NUMBER
    // ==========================================

    @Test
    void createAccount_ShouldReturnBadRequest_WhenAccountNumberIsMissing()
            throws Exception {

        mockMvc.perform(post("/accounts")
                        .principal(PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "accountNumber": "",
                                    "ownerName": "Otman",
                                    "balance": 1000.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(accountService);
    }

    // ==========================================
    // 9. GET TRANSACTION HISTORY
    // ==========================================

    @Test
    void getTransactions_ShouldReturnTransactionHistory_WhenAccountExists()
            throws Exception {

        TransactionResponse response = new TransactionResponse(
                1L,
                TransactionType.DEPOSIT,
                new BigDecimal("500.00"),
                null,
                1L,
                LocalDateTime.of(2026, 12, 24, 12, 0)
        );

        when(accountService.getTransactions(1L, 0, 10, USERNAME))
                .thenReturn(new PageImpl<>(List.of(response)));

        mockMvc.perform(get("/accounts/1/transactions")
                        .principal(PRINCIPAL)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].transactionType")
                        .value("DEPOSIT"))
                .andExpect(jsonPath("$.content[0].amount").value(500.00))
                .andExpect(jsonPath("$.content[0].sourceAccountId")
                        .doesNotExist())
                .andExpect(jsonPath("$.content[0].targetAccountId").value(1))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(accountService).getTransactions(1L, 0, 10, USERNAME);
    }
}
