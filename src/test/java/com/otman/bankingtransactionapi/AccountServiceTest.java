
package com.otman.bankingtransactionapi;

import com.otman.bankingtransactionapi.dto.AccountResponse;
import com.otman.bankingtransactionapi.dto.CreateAccountRequest;
import com.otman.bankingtransactionapi.dto.DepositRequest;
import com.otman.bankingtransactionapi.dto.TransferRequest;
import com.otman.bankingtransactionapi.dto.WithdrawRequest;
import com.otman.bankingtransactionapi.entity.Account;
import com.otman.bankingtransactionapi.entity.User;
import com.otman.bankingtransactionapi.exception.AccountNotFoundException;
import com.otman.bankingtransactionapi.exception.DuplicateAccountNumberException;
import com.otman.bankingtransactionapi.exception.InsufficientBalanceException;
import com.otman.bankingtransactionapi.repository.AccountRepository;
import com.otman.bankingtransactionapi.repository.UserRepository;
import com.otman.bankingtransactionapi.service.AccountService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {

    private static final String USERNAME = "otman";

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AccountService accountService;

    private User user;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        user = new User(USERNAME, "password");
    }

    @Test
    void createAccount_ShouldCreateAccount_WhenAccountNumberIsUnique() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setAccountNumber("TR1001");
        request.setOwnerName("Some Name");
        request.setBalance(BigDecimal.valueOf(5000));

        Account savedAccount = new Account();
        savedAccount.setAccountNumber("TR1001");
        savedAccount.setOwnerName(USERNAME);
        savedAccount.setBalance(BigDecimal.valueOf(5000));

        when(accountRepository.findByAccountNumber("TR1001"))
                .thenReturn(Optional.empty());
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(user));
        when(accountRepository.save(any(Account.class)))
                .thenReturn(savedAccount);

        AccountResponse response = accountService.createAccount(request, USERNAME);

        assertEquals("TR1001", response.getAccountNumber());
        assertEquals(USERNAME, response.getOwnerName());
        assertEquals(BigDecimal.valueOf(5000), response.getBalance());

        verify(accountRepository).save(any(Account.class));
        verify(userRepository).findByUsername(USERNAME);
    }

    @Test
    void createAccount_ShouldThrowException_WhenAccountNumberAlreadyExists() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setAccountNumber("TR1001");
        request.setBalance(BigDecimal.valueOf(5000));

        Account existingAccount = new Account();
        existingAccount.setAccountNumber("TR1001");

        when(accountRepository.findByAccountNumber("TR1001"))
                .thenReturn(Optional.of(existingAccount));

        assertThrows(
                DuplicateAccountNumberException.class,
                () -> accountService.createAccount(request, USERNAME)
        );

        verify(accountRepository, never()).save(any(Account.class));
        verify(userRepository, never()).findByUsername(anyString());
    }

    @Test
    void deposit_ShouldIncreaseBalance_WhenAccountBelongsToUser() {
        DepositRequest request = new DepositRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(500));

        Account account = new Account();
        account.setBalance(BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response = accountService.deposit(request, USERNAME);

        assertEquals(BigDecimal.valueOf(1500), response.getBalance());

        verify(accountRepository).findByIdAndUser_Username(1L, USERNAME);
        verify(accountRepository).save(account);
    }

    @Test
    void deposit_ShouldThrowException_WhenAccountDoesNotBelongToUser() {
        DepositRequest request = new DepositRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(500));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.deposit(request, USERNAME)
        );

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void withdraw_ShouldDecreaseBalance_WhenBalanceIsSufficient() {
        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(300));

        Account account = new Account();
        account.setBalance(BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response = accountService.withdraw(request, USERNAME);

        assertEquals(BigDecimal.valueOf(700), response.getBalance());

        verify(accountRepository).save(account);
    }

    @Test
    void withdraw_ShouldThrowException_WhenBalanceIsInsufficient() {
        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(1500));

        Account account = new Account();
        account.setBalance(BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        assertThrows(
                InsufficientBalanceException.class,
                () -> accountService.withdraw(request, USERNAME)
        );

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void transfer_ShouldMoveMoneyBetweenAccounts_WhenBothBelongToUser() {
        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(400));

        Account fromAccount = new Account();
        fromAccount.setBalance(BigDecimal.valueOf(1000));

        Account toAccount = new Account();
        toAccount.setBalance(BigDecimal.valueOf(500));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(fromAccount));
        when(accountRepository.findByIdAndUser_Username(2L, USERNAME))
                .thenReturn(Optional.of(toAccount));

        String result = accountService.transfer(request, USERNAME);

        assertEquals("Transfer successful", result);
        assertEquals(BigDecimal.valueOf(600), fromAccount.getBalance());
        assertEquals(BigDecimal.valueOf(900), toAccount.getBalance());

        verify(accountRepository).save(fromAccount);
        verify(accountRepository).save(toAccount);
    }

    @Test
    void transfer_ShouldFail_WhenDestinationAccountDoesNotBelongToUser() {
        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(400));

        Account fromAccount = new Account();
        fromAccount.setBalance(BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(fromAccount));
        when(accountRepository.findByIdAndUser_Username(2L, USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.transfer(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), fromAccount.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void transfer_ShouldThrowException_WhenTransferringToSameAccount() {
        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(1L);
        request.setAmount(BigDecimal.valueOf(400));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.transfer(request, USERNAME)
        );

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void getAllAccounts_ShouldReturnOnlyAccountsBelongingToUser() {
        Account account = new Account();
        account.setAccountNumber("TR1001");
        account.setOwnerName(USERNAME);
        account.setBalance(BigDecimal.valueOf(5000));

        when(accountRepository.findAllByUser_Username(
                eq(USERNAME),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(account)));

        var response = accountService.getAllAccounts(0, 10, USERNAME);

        assertEquals(1, response.getTotalElements());
        assertEquals("TR1001", response.getContent().get(0).getAccountNumber());

        verify(accountRepository).findAllByUser_Username(
                eq(USERNAME),
                any(Pageable.class)
        );
    }
}
