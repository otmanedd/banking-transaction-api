
package com.serhat.bankingtransactionapi.service;

import com.serhat.bankingtransactionapi.dto.AccountResponse;
import com.serhat.bankingtransactionapi.dto.CreateAccountRequest;
import com.serhat.bankingtransactionapi.dto.DepositRequest;
import com.serhat.bankingtransactionapi.dto.TransferRequest;
import com.serhat.bankingtransactionapi.dto.WithdrawRequest;
import com.serhat.bankingtransactionapi.entity.Account;
import com.serhat.bankingtransactionapi.entity.User;
import com.serhat.bankingtransactionapi.exception.AccountNotFoundException;
import com.serhat.bankingtransactionapi.exception.DuplicateAccountNumberException;
import com.serhat.bankingtransactionapi.exception.InsufficientBalanceException;
import com.serhat.bankingtransactionapi.repository.AccountRepository;
import com.serhat.bankingtransactionapi.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AccountService {

    private static final Logger logger = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    public AccountService(AccountRepository accountRepository, UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    public AccountResponse createAccount(CreateAccountRequest request, String username) {

        if (accountRepository.findByAccountNumber(request.getAccountNumber()).isPresent()) {
            throw new DuplicateAccountNumberException(
                    "Account number already exists: " + request.getAccountNumber()
            );
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));

        Account account = new Account();
        account.setAccountNumber(request.getAccountNumber());
        account.setOwnerName(user.getUsername());
        account.setBalance(request.getBalance());
        account.setUser(user);

        Account savedAccount = accountRepository.save(account);

        logger.info("Account created for user: {}", username);

        return toResponse(savedAccount);
    }

    public Page<AccountResponse> getAllAccounts(int page, int size, String username) {

        Pageable pageable = PageRequest.of(page, size);

        return accountRepository.findAllByUser_Username(username, pageable)
                .map(this::toResponse);
    }

    public AccountResponse getAccountById(Long id, String username) {

        Account account = findOwnedAccount(id, username);

        return toResponse(account);
    }

    @Transactional
    public AccountResponse deposit(DepositRequest request, String username) {

        Account account = findOwnedAccount(request.getAccountId(), username);

        validateAmount(request.getAmount(), "Deposit");

        account.setBalance(account.getBalance().add(request.getAmount()));

        return toResponse(accountRepository.save(account));
    }

    @Transactional
    public AccountResponse withdraw(WithdrawRequest request, String username) {

        Account account = findOwnedAccount(request.getAccountId(), username);

        validateAmount(request.getAmount(), "Withdraw");

        if (account.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }

        account.setBalance(account.getBalance().subtract(request.getAmount()));

        return toResponse(accountRepository.save(account));
    }

    @Transactional
    public String transfer(TransferRequest request, String username) {

        if (request.getFromAccountId().equals(request.getToAccountId())) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        Account fromAccount = findOwnedAccount(request.getFromAccountId(), username);
        Account toAccount = findOwnedAccount(request.getToAccountId(), username);

        validateAmount(request.getAmount(), "Transfer");

        if (fromAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(request.getAmount()));
        toAccount.setBalance(toAccount.getBalance().add(request.getAmount()));

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        logger.info("Transfer successful for user: {}", username);

        return "Transfer successful";
    }

    private Account findOwnedAccount(Long id, String username) {

        return accountRepository.findByIdAndUser_Username(id, username)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Account not found with id: " + id
                ));
    }

    private void validateAmount(BigDecimal amount, String operation) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    operation + " amount must be greater than zero"
            );
        }
    }

    private AccountResponse toResponse(Account account) {

        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getOwnerName(),
                account.getBalance(),
                account.getCreatedAt()
        );
    }
}
