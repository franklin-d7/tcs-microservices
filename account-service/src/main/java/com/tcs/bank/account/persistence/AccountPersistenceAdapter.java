package com.tcs.bank.account.persistence;

import com.tcs.bank.account.domain.exception.DuplicateAccountNumberException;
import com.tcs.bank.account.domain.model.Account;
import com.tcs.bank.account.domain.repository.AccountRepository;
import com.tcs.bank.account.persistence.repository.AccountJpaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AccountPersistenceAdapter implements AccountRepository {

    private final AccountJpaRepository accountJpaRepository;
    private final AccountEntityMapper accountEntityMapper;

    public AccountPersistenceAdapter(AccountJpaRepository accountJpaRepository, AccountEntityMapper accountEntityMapper) {
        this.accountJpaRepository = accountJpaRepository;
        this.accountEntityMapper = accountEntityMapper;
    }

    @Override
    public Account save(Account account) {
        try {
            var entity = accountJpaRepository.saveAndFlush(accountEntityMapper.toEntity(account));
            return accountEntityMapper.toDomain(entity);
        } catch (DataIntegrityViolationException exception) {
            // The unique constraint remains the final guard when concurrent requests choose the same number.
            throw new DuplicateAccountNumberException(exception);
        }
    }

    @Override
    public Optional<Account> findById(UUID accountId) {
        return accountJpaRepository.findById(accountId).map(accountEntityMapper::toDomain);
    }

    @Override
    public Optional<Account> findByIdForUpdate(UUID accountId) {
        return accountJpaRepository.findByIdForUpdate(accountId).map(accountEntityMapper::toDomain);
    }

    @Override
    public List<Account> findAll() {
        return accountJpaRepository.findAllByOrderByAccountNumberAsc().stream()
                .map(accountEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<Account> findByCustomerId(UUID customerId) {
        return accountJpaRepository.findByCustomerIdOrderByAccountNumberAsc(customerId).stream()
                .map(accountEntityMapper::toDomain)
                .toList();
    }

    @Override
    public boolean accountNumberExists(String accountNumber) {
        return accountJpaRepository.existsByAccountNumber(accountNumber);
    }

    @Override
    public boolean accountNumberExistsForAnotherAccount(String accountNumber, UUID accountId) {
        return accountJpaRepository.existsByAccountNumberAndIdNot(accountNumber, accountId);
    }
}
