package com.tcs.bank.account.domain.repository;

import com.tcs.bank.account.domain.model.Account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository {

    Account save(Account account);

    Optional<Account> findById(UUID accountId);

    Optional<Account> findByIdForUpdate(UUID accountId);

    List<Account> findAll();

    List<Account> findByCustomerId(UUID customerId);

    boolean accountNumberExists(String accountNumber);

    boolean accountNumberExistsForAnotherAccount(String accountNumber, UUID accountId);
}
