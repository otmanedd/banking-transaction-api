
package com.otman.bankingtransactionapi.repository;

import com.otman.bankingtransactionapi.entity.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAccountNumber(String accountNumber);

    Page<Account> findAllByUser_Username(String username, Pageable pageable);

    Optional<Account> findByIdAndUser_Username(Long id, String username);
}
