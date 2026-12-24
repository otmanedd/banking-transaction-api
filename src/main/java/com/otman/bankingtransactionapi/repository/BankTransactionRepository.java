package com.otman.bankingtransactionapi.repository;

import com.otman.bankingtransactionapi.entity.BankTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankTransactionRepository
        extends JpaRepository<BankTransaction, Long> {

    Page<BankTransaction> findBySourceAccount_IdOrTargetAccount_Id(
            Long sourceAccountId,
            Long targetAccountId,
            Pageable pageable
    );
}
