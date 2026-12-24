
package com.otman.bankingtransactionapi.controller;

import com.otman.bankingtransactionapi.dto.AccountResponse;
import com.otman.bankingtransactionapi.dto.TransactionResponse;
import com.otman.bankingtransactionapi.dto.CreateAccountRequest;
import com.otman.bankingtransactionapi.dto.DepositRequest;
import com.otman.bankingtransactionapi.dto.TransferRequest;
import com.otman.bankingtransactionapi.dto.WithdrawRequest;
import com.otman.bankingtransactionapi.service.AccountService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @Operation(summary = "Create a new bank account")
    @PostMapping
    public AccountResponse createAccount(
            @Valid @RequestBody CreateAccountRequest request,
            Principal principal
    ) {
        return accountService.createAccount(request, principal.getName());
    }

    @Operation(summary = "Get all accounts with pagination")
    @GetMapping
    public Page<AccountResponse> getAllAccounts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Principal principal
    ) {
        return accountService.getAllAccounts(page, size, principal.getName());
    }

    @Operation(summary = "Get account by id")
    @GetMapping("/{id}")
    public AccountResponse getAccountById(
            @PathVariable Long id,
            Principal principal
    ) {
        return accountService.getAccountById(id, principal.getName());
    }

    @Operation(summary = "Deposit money into account")
    @PostMapping("/deposit")
    public AccountResponse deposit(
            @Valid @RequestBody DepositRequest request,
            Principal principal
    ) {
        return accountService.deposit(request, principal.getName());
    }

    @Operation(summary = "Withdraw money from account")
    @PostMapping("/withdraw")
    public AccountResponse withdraw(
            @Valid @RequestBody WithdrawRequest request,
            Principal principal
    ) {
        return accountService.withdraw(request, principal.getName());
    }

    @Operation(summary = "Transfer money between accounts")
    @PostMapping("/transfer")
    public String transfer(
            @Valid @RequestBody TransferRequest request,
            Principal principal
    ) {
        return accountService.transfer(request, principal.getName());
    }

    @Operation(summary = "Get transaction history for an account")
    @GetMapping("/{id}/transactions")
    public Page<TransactionResponse> getTransactions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Principal principal
    ) {
        return accountService.getTransactions(id, page, size, principal.getName());
    }

}
