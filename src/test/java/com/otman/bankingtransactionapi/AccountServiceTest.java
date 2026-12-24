
package com.otman.bankingtransactionapi;

import com.otman.bankingtransactionapi.dto.AccountResponse;
import com.otman.bankingtransactionapi.dto.CreateAccountRequest;
import com.otman.bankingtransactionapi.dto.DepositRequest;
import com.otman.bankingtransactionapi.dto.TransferRequest;
import com.otman.bankingtransactionapi.dto.TransactionResponse;
import com.otman.bankingtransactionapi.dto.WithdrawRequest;
import com.otman.bankingtransactionapi.entity.Account;
import com.otman.bankingtransactionapi.entity.BankTransaction;
import com.otman.bankingtransactionapi.enums.TransactionType;
import com.otman.bankingtransactionapi.entity.User;
import com.otman.bankingtransactionapi.exception.AccountNotFoundException;
import com.otman.bankingtransactionapi.exception.DuplicateAccountNumberException;
import com.otman.bankingtransactionapi.exception.InsufficientBalanceException;
import com.otman.bankingtransactionapi.repository.AccountRepository;
import com.otman.bankingtransactionapi.repository.BankTransactionRepository;
import com.otman.bankingtransactionapi.repository.UserRepository;
import com.otman.bankingtransactionapi.service.AccountService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    private static final String USERNAME = "otman";

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BankTransactionRepository bankTransactionRepository;

    @InjectMocks
    private AccountService accountService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User(USERNAME, "password");
    }

    // Helper: create an Account with a specific ID for unit tests
    private Account createAccount(Long id, BigDecimal balance) {
        Account account = new Account();
        account.setBalance(balance);

        try {
            Field idField = Account.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(account, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(
                    "Could not set account ID for test", e
            );
        }

        return account;
    }

    // ==========================================
    // 1. CREATE ACCOUNT TESTS
    // ==========================================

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

        AccountResponse response =
                accountService.createAccount(request, USERNAME);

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
    void createAccount_ShouldThrowException_WhenUserDoesNotExist() {

        CreateAccountRequest request = new CreateAccountRequest();
        request.setAccountNumber("TR1002");
        request.setBalance(BigDecimal.valueOf(5000));

        when(accountRepository.findByAccountNumber("TR1002"))
                .thenReturn(Optional.empty());

        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> accountService.createAccount(request, USERNAME)
        );

        verify(accountRepository, never()).save(any(Account.class));
    }

    // ==========================================
    // 2. DEPOSIT TESTS
    // ==========================================

    @Test
    void deposit_ShouldIncreaseBalance_WhenAccountBelongsToUser() {

        DepositRequest request = new DepositRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(500));

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response =
                accountService.deposit(request, USERNAME);

        assertEquals(BigDecimal.valueOf(1500), response.getBalance());

        verify(accountRepository)
                .findByIdAndUser_Username(1L, USERNAME);

        verify(accountRepository).save(account);
    }

    @Test
    void deposit_ShouldThrowException_WhenAmountIsNegative() {

        DepositRequest request = new DepositRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(-100));

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.deposit(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), account.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void deposit_ShouldThrowException_WhenAmountIsZero() {

        DepositRequest request = new DepositRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.ZERO);

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.deposit(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), account.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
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

    // ==========================================
    // 3. WITHDRAW TESTS
    // ==========================================

    @Test
    void withdraw_ShouldDecreaseBalance_WhenBalanceIsSufficient() {

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(300));

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response =
                accountService.withdraw(request, USERNAME);

        assertEquals(BigDecimal.valueOf(700), response.getBalance());

        verify(accountRepository).save(account);
    }

    @Test
    void withdraw_ShouldThrowException_WhenAmountIsNegative() {

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(-100));

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.withdraw(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), account.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void withdraw_ShouldThrowException_WhenBalanceIsInsufficient() {

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(1500));

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        assertThrows(
                InsufficientBalanceException.class,
                () -> accountService.withdraw(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), account.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void withdraw_ShouldThrowException_WhenAmountIsZero() {

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.ZERO);

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.withdraw(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), account.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void withdraw_ShouldAllowFullBalanceWithdrawal_WhenAmountEqualsBalance() {

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(1000));

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response =
                accountService.withdraw(request, USERNAME);

        assertEquals(BigDecimal.ZERO, account.getBalance());
        assertEquals(BigDecimal.ZERO, response.getBalance());

        verify(accountRepository).save(account);
    }

    // ==========================================
    // 4. TRANSFER TESTS
    // ==========================================

    @Test
    void transfer_ShouldMoveMoneyBetweenAccounts_WhenBothBelongToUser() {

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(400));

        Account fromAccount = createAccount(1L, BigDecimal.valueOf(1000));
        Account toAccount = createAccount(2L, BigDecimal.valueOf(500));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(1L, USERNAME))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(2L, USERNAME))
                .thenReturn(Optional.of(toAccount));

        String result = accountService.transfer(request, USERNAME);

        assertEquals("Transfer successful", result);

        assertEquals(BigDecimal.valueOf(600), fromAccount.getBalance());
        assertEquals(BigDecimal.valueOf(900), toAccount.getBalance());

        verify(accountRepository)
                .findByIdAndUser_UsernameForUpdate(1L, USERNAME);

        verify(accountRepository)
                .findByIdAndUser_UsernameForUpdate(2L, USERNAME);

        verify(accountRepository).save(fromAccount);
        verify(accountRepository).save(toAccount);
    }

    @Test
    void transfer_ShouldFail_WhenDestinationAccountDoesNotBelongToUser() {

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(400));

        Account fromAccount = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(1L, USERNAME))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(2L, USERNAME))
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

        verify(accountRepository, never())
                .findByIdAndUser_UsernameForUpdate(anyLong(), anyString());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void transfer_ShouldThrowException_WhenAmountIsNegative() {

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(-100));

        Account fromAccount = createAccount(1L, BigDecimal.valueOf(1000));
        Account toAccount = createAccount(2L, BigDecimal.valueOf(500));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(1L, USERNAME))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(2L, USERNAME))
                .thenReturn(Optional.of(toAccount));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.transfer(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), fromAccount.getBalance());
        assertEquals(BigDecimal.valueOf(500), toAccount.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void transfer_ShouldThrowException_WhenAmountIsZero() {

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.ZERO);

        Account fromAccount = createAccount(1L, BigDecimal.valueOf(1000));
        Account toAccount = createAccount(2L, BigDecimal.valueOf(500));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(1L, USERNAME))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(2L, USERNAME))
                .thenReturn(Optional.of(toAccount));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.transfer(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), fromAccount.getBalance());
        assertEquals(BigDecimal.valueOf(500), toAccount.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void transfer_ShouldThrowException_WhenBalanceIsInsufficient() {

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(1500));

        Account fromAccount = createAccount(1L, BigDecimal.valueOf(1000));
        Account toAccount = createAccount(2L, BigDecimal.valueOf(500));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(1L, USERNAME))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(2L, USERNAME))
                .thenReturn(Optional.of(toAccount));

        assertThrows(
                InsufficientBalanceException.class,
                () -> accountService.transfer(request, USERNAME)
        );

        assertEquals(BigDecimal.valueOf(1000), fromAccount.getBalance());
        assertEquals(BigDecimal.valueOf(500), toAccount.getBalance());

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void transfer_ShouldThrowException_WhenSourceAccountDoesNotBelongToUser() {

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(400));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(1L, USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.transfer(request, USERNAME)
        );

        verify(accountRepository, never())
                .findByIdAndUser_UsernameForUpdate(2L, USERNAME);

        verify(accountRepository, never()).save(any(Account.class));
    }

    // ==========================================
    // 5. GET ACCOUNTS TESTS
    // ==========================================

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

        assertEquals(
                "TR1001",
                response.getContent().get(0).getAccountNumber()
        );

        verify(accountRepository).findAllByUser_Username(
                eq(USERNAME),
                any(Pageable.class)
        );
    }


    // ==========================================
    // 6. TRANSACTION HISTORY TESTS
    // ==========================================

    @Test
    void deposit_ShouldSaveDepositTransaction() {

        DepositRequest request = new DepositRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(500));

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        accountService.deposit(request, USERNAME);

        org.mockito.ArgumentCaptor<BankTransaction> captor =
                org.mockito.ArgumentCaptor.forClass(BankTransaction.class);

        verify(bankTransactionRepository).save(captor.capture());

        BankTransaction savedTransaction = captor.getValue();

        assertEquals(TransactionType.DEPOSIT, savedTransaction.getTransactionType());
        assertEquals(BigDecimal.valueOf(500), savedTransaction.getAmount());
        assertNull(savedTransaction.getSourceAccount());
        assertEquals(account, savedTransaction.getTargetAccount());
    }

    @Test
    void withdraw_ShouldSaveWithdrawalTransaction() {

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.valueOf(300));

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        accountService.withdraw(request, USERNAME);

        org.mockito.ArgumentCaptor<BankTransaction> captor =
                org.mockito.ArgumentCaptor.forClass(BankTransaction.class);

        verify(bankTransactionRepository).save(captor.capture());

        BankTransaction savedTransaction = captor.getValue();

        assertEquals(TransactionType.WITHDRAWAL, savedTransaction.getTransactionType());
        assertEquals(BigDecimal.valueOf(300), savedTransaction.getAmount());
        assertEquals(account, savedTransaction.getSourceAccount());
        assertNull(savedTransaction.getTargetAccount());
    }

    @Test
    void transfer_ShouldSaveTransferTransactionWithBothAccounts() {

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(400));

        Account fromAccount = createAccount(1L, BigDecimal.valueOf(1000));
        Account toAccount = createAccount(2L, BigDecimal.valueOf(500));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(1L, USERNAME))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository.findByIdAndUser_UsernameForUpdate(2L, USERNAME))
                .thenReturn(Optional.of(toAccount));

        accountService.transfer(request, USERNAME);

        org.mockito.ArgumentCaptor<BankTransaction> captor =
                org.mockito.ArgumentCaptor.forClass(BankTransaction.class);

        verify(bankTransactionRepository).save(captor.capture());

        BankTransaction savedTransaction = captor.getValue();

        assertEquals(TransactionType.TRANSFER, savedTransaction.getTransactionType());
        assertEquals(BigDecimal.valueOf(400), savedTransaction.getAmount());
        assertEquals(fromAccount, savedTransaction.getSourceAccount());
        assertEquals(toAccount, savedTransaction.getTargetAccount());
    }

    @Test
    void getTransactions_ShouldReturnHistory_WhenAccountBelongsToUser() {

        Account account = createAccount(1L, BigDecimal.valueOf(1000));

        BankTransaction transaction = new BankTransaction(
                TransactionType.DEPOSIT,
                BigDecimal.valueOf(500),
                null,
                account
        );

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.of(account));

        when(bankTransactionRepository.findBySourceAccount_IdOrTargetAccount_Id(
                eq(1L),
                eq(1L),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(transaction)));

        var response = accountService.getTransactions(1L, 0, 10, USERNAME);

        assertEquals(1, response.getTotalElements());

        TransactionResponse result = response.getContent().get(0);

        assertEquals(TransactionType.DEPOSIT, result.getTransactionType());
        assertEquals(BigDecimal.valueOf(500), result.getAmount());
        assertNull(result.getSourceAccountId());
        assertEquals(1L, result.getTargetAccountId());

        org.mockito.ArgumentCaptor<Pageable> pageableCaptor =
                org.mockito.ArgumentCaptor.forClass(Pageable.class);

        verify(bankTransactionRepository).findBySourceAccount_IdOrTargetAccount_Id(
                eq(1L),
                eq(1L),
                pageableCaptor.capture()
        );

        Sort sort = pageableCaptor.getValue().getSort();

        assertEquals(Sort.Direction.DESC, sort.getOrderFor("createdAt").getDirection());
        assertEquals(Sort.Direction.DESC, sort.getOrderFor("id").getDirection());
    }

    @Test
    void getTransactions_ShouldThrowException_WhenAccountDoesNotBelongToUser() {

        when(accountRepository.findByIdAndUser_Username(1L, USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.getTransactions(1L, 0, 10, USERNAME)
        );

        verifyNoInteractions(bankTransactionRepository);
    }

}
