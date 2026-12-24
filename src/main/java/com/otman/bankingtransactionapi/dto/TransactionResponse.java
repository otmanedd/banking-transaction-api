package com.otman.bankingtransactionapi.dto;

import com.otman.bankingtransactionapi.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionResponse {

    private Long id;
    private TransactionType transactionType;
    private BigDecimal amount;
    private Long sourceAccountId;
    private Long targetAccountId;
    private LocalDateTime createdAt;

    public TransactionResponse() {
    }

    public TransactionResponse(
            Long id,
            TransactionType transactionType,
            BigDecimal amount,
            Long sourceAccountId,
            Long targetAccountId,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.transactionType = transactionType;
        this.amount = amount;
        this.sourceAccountId = sourceAccountId;
        this.targetAccountId = targetAccountId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Long getSourceAccountId() {
        return sourceAccountId;
    }

    public Long getTargetAccountId() {
        return targetAccountId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
