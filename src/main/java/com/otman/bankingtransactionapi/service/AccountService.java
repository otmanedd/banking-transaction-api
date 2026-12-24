package com.otman.bankingtransactionapi.service;

import com.otman.bankingtransactionapi.dto.AccountResponse;
import com.otman.bankingtransactionapi.dto.CreateAccountRequest;
import com.otman.bankingtransactionapi.dto.DepositRequest;
import com.otman.bankingtransactionapi.dto.TransactionResponse;
import com.otman.bankingtransactionapi.dto.TransferRequest;
import com.otman.bankingtransactionapi.dto.WithdrawRequest;
import com.otman.bankingtransactionapi.entity.Account;
import com.otman.bankingtransactionapi.entity.BankTransaction;
import com.otman.bankingtransactionapi.entity.User;
import com.otman.bankingtransactionapi.enums.TransactionType;
import com.otman.bankingtransactionapi.exception.AccountNotFoundException;
import com.otman.bankingtransactionapi.exception.DuplicateAccountNumberException;
import com.otman.bankingtransactionapi.exception.InsufficientBalanceException;
import com.otman.bankingtransactionapi.repository.AccountRepository;
import com.otman.bankingtransactionapi.repository.BankTransactionRepository;
import com.otman.bankingtransactionapi.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AccountService {

    private static final Logger logger = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final BankTransactionRepository bankTransactionRepository;

    public AccountService(
            AccountRepository accountRepository,
            UserRepository userRepository,
            BankTransactionRepository bankTransactionRepository
    ) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.bankTransactionRepository = bankTransactionRepository;
    }

    // Create account for the authenticated user
    public AccountResponse createAccount(CreateAccountRequest request, String username) {

        if (accountRepository.findByAccountNumber(request.getAccountNumber()).isPresent()) {
            logger.warn("Account creation failed. Duplicate account number: {}", request.getAccountNumber());

            throw new DuplicateAccountNumberException(
                    "Account number already exists: " + request.getAccountNumber()
            );
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Authenticated user not found"));

        Account account = new Account();
        account.setAccountNumber(request.getAccountNumber());
        account.setOwnerName(user.getUsername());
        account.setBalance(request.getBalance());
        account.setUser(user);

        Account savedAccount = accountRepository.save(account);

        logger.info("Account created successfully. Account id: {}, username: {}",
                savedAccount.getId(),
                username
        );

        return toResponse(savedAccount);
    }

    // Get only accounts belonging to the authenticated user
    public Page<AccountResponse> getAllAccounts(int page, int size, String username) {

        Pageable pageable = PageRequest.of(page, size);

        logger.info("Fetching accounts for user: {}. Page: {}, size: {}",
                username, page, size
        );

        return accountRepository.findAllByUser_Username(username, pageable)
                .map(this::toResponse);
    }

    // Get account only if it belongs to the authenticated user
    public AccountResponse getAccountById(Long id, String username) {

        Account account = findOwnedAccount(id, username);

        logger.info("Account fetched successfully. Account id: {}, user: {}", id, username);

        return toResponse(account);
    }

    // Deposit money and record the transaction
    @Transactional
    public AccountResponse deposit(DepositRequest request, String username) {

        Account account = findOwnedAccount(request.getAccountId(), username);

        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("Deposit failed. Invalid amount: {}", request.getAmount());
            throw new IllegalArgumentException("Deposit amount must be greater than zero");
        }

        account.setBalance(account.getBalance().add(request.getAmount()));

        Account savedAccount = accountRepository.save(account);

        BankTransaction transaction = new BankTransaction(
                TransactionType.DEPOSIT,
                request.getAmount(),
                null,
                savedAccount
        );

        bankTransactionRepository.save(transaction);

        logger.info("Deposit successful. Account id: {}, amount: {}, new balance: {}",
                savedAccount.getId(),
                request.getAmount(),
                savedAccount.getBalance()
        );

        return toResponse(savedAccount);
    }

    // Withdraw money and record the transaction
    @Transactional
    public AccountResponse withdraw(WithdrawRequest request, String username) {

        Account account = findOwnedAccount(request.getAccountId(), username);

        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("Withdraw failed. Invalid amount: {}", request.getAmount());
            throw new IllegalArgumentException("Withdraw amount must be greater than zero");
        }

        if (account.getBalance().compareTo(request.getAmount()) < 0) {
            logger.warn("Withdraw failed. Insufficient balance. Account id: {}, balance: {}, requested amount: {}",
                    account.getId(),
                    account.getBalance(),
                    request.getAmount()
            );

            throw new InsufficientBalanceException("Insufficient balance");
        }

        account.setBalance(account.getBalance().subtract(request.getAmount()));

        Account savedAccount = accountRepository.save(account);

        BankTransaction transaction = new BankTransaction(
                TransactionType.WITHDRAWAL,
                request.getAmount(),
                savedAccount,
                null
        );

        bankTransactionRepository.save(transaction);

        logger.info("Withdraw successful. Account id: {}, amount: {}, new balance: {}",
                savedAccount.getId(),
                request.getAmount(),
                savedAccount.getBalance()
        );

        return toResponse(savedAccount);
    }

    // Transfer money and record the transaction
    @Transactional
    public String transfer(TransferRequest request, String username) {

        Long fromId = request.getFromAccountId();
        Long toId = request.getToAccountId();

        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Cannot transfer money to the same account");
        }

        // Lock accounts in ascending ID order to reduce deadlock risk
        Account firstAccount;
        Account secondAccount;

        if (fromId < toId) {
            firstAccount = findOwnedAccountForUpdate(fromId, username);
            secondAccount = findOwnedAccountForUpdate(toId, username);
        } else {
            firstAccount = findOwnedAccountForUpdate(toId, username);
            secondAccount = findOwnedAccountForUpdate(fromId, username);
        }

        Account fromAccount = fromId.equals(firstAccount.getId())
                ? firstAccount
                : secondAccount;

        Account toAccount = toId.equals(firstAccount.getId())
                ? firstAccount
                : secondAccount;

        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("Transfer failed. Invalid amount: {}", request.getAmount());
            throw new IllegalArgumentException("Transfer amount must be greater than zero");
        }

        if (fromAccount.getBalance().compareTo(request.getAmount()) < 0) {
            logger.warn("Transfer failed. Insufficient balance. Sender account id: {}, balance: {}, requested amount: {}",
                    fromAccount.getId(),
                    fromAccount.getBalance(),
                    request.getAmount()
            );

            throw new InsufficientBalanceException("Insufficient balance");
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(request.getAmount()));
        toAccount.setBalance(toAccount.getBalance().add(request.getAmount()));

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        BankTransaction transaction = new BankTransaction(
                TransactionType.TRANSFER,
                request.getAmount(),
                fromAccount,
                toAccount
        );

        bankTransactionRepository.save(transaction);

        logger.info("Transfer successful. From account id: {}, to account id: {}, amount: {}, user: {}",
                fromAccount.getId(),
                toAccount.getId(),
                request.getAmount(),
                username
        );

        return "Transfer successful";
    }

    // Get transaction history for an account owned by the authenticated user
    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactions(
            Long accountId,
            int page,
            int size,
            String username
    ) {

        // Verify account ownership before retrieving transactions
        findOwnedAccount(accountId, username);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );

        return bankTransactionRepository
                .findBySourceAccount_IdOrTargetAccount_Id(
                        accountId,
                        accountId,
                        pageable
                )
                .map(this::toTransactionResponse);
    }

    // Find an account only if it belongs to the authenticated user
    private Account findOwnedAccount(Long id, String username) {

        return accountRepository.findByIdAndUser_Username(id, username)
                .orElseThrow(() -> {
                    logger.warn("Account access denied or account not found. Account id: {}, user: {}",
                            id, username
                    );

                    return new AccountNotFoundException("Account not found with id: " + id);
                });
    }

    // Find and lock an account owned by the authenticated user
    private Account findOwnedAccountForUpdate(Long id, String username) {

        return accountRepository.findByIdAndUser_UsernameForUpdate(id, username)
                .orElseThrow(() -> {
                    logger.warn("Account access denied or account not found. Account id: {}, user: {}",
                            id, username
                    );

                    return new AccountNotFoundException("Account not found with id: " + id);
                });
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

    private TransactionResponse toTransactionResponse(BankTransaction transaction) {

        return new TransactionResponse(
                transaction.getId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getSourceAccount() != null
                        ? transaction.getSourceAccount().getId()
                        : null,
                transaction.getTargetAccount() != null
                        ? transaction.getTargetAccount().getId()
                        : null,
                transaction.getCreatedAt()
        );
    }
}
