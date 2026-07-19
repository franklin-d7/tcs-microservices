package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.exception.AccountNotFoundException;
import com.tcs.bank.account.domain.exception.CustomerInactiveException;
import com.tcs.bank.account.domain.exception.CustomerProjectionNotReadyException;
import com.tcs.bank.account.domain.exception.DuplicateAccountNumberException;
import com.tcs.bank.account.domain.model.Account;
import com.tcs.bank.account.domain.repository.AccountRepository;
import com.tcs.bank.account.domain.repository.MovementRepository;
import com.tcs.bank.account.customerprojection.CustomerProjectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AccountApplicationService {

    private final AccountRepository accountRepository;
    private final MovementRepository movementRepository;
    private final CustomerProjectionRepository customerProjectionRepository;

    public AccountApplicationService(
            AccountRepository accountRepository,
            MovementRepository movementRepository,
            CustomerProjectionRepository customerProjectionRepository
    ) {
        this.accountRepository = accountRepository;
        this.movementRepository = movementRepository;
        this.customerProjectionRepository = customerProjectionRepository;
    }

    public AccountResult create(CreateAccountCommand command) {
        var customer = customerProjectionRepository.findByCustomerId(command.customerId())
                .orElseThrow(() -> new CustomerProjectionNotReadyException(command.customerId()));
        if (!customer.isActive()) {
            throw new CustomerInactiveException(command.customerId());
        }

        var accountNumber = normalizeAccountNumber(command.accountNumber());
        if (accountRepository.accountNumberExists(accountNumber)) {
            throw new DuplicateAccountNumberException();
        }

        var account = Account.open(
                UUID.randomUUID(),
                command.customerId(),
                accountNumber,
                command.accountType(),
                command.initialBalance()
        );
        account = accountRepository.save(account);

        if (account.initialBalance().compareTo(BigDecimal.ZERO) != 0) {
            var openingMovement = account.recordOpeningMovement(UUID.randomUUID(), Instant.now());
            movementRepository.save(openingMovement);
            account = accountRepository.save(account);
        }
        return AccountResult.from(account);
    }

    @Transactional(readOnly = true)
    public AccountResult getById(UUID accountId) {
        return AccountResult.from(requiredAccount(accountId));
    }

    @Transactional(readOnly = true)
    public List<AccountResult> list() {
        return accountRepository.findAll().stream()
                .map(AccountResult::from)
                .toList();
    }

    public AccountResult update(UUID accountId, UpdateAccountCommand command) {
        var account = requiredAccount(accountId);
        var accountNumber = normalizeAccountNumber(command.accountNumber());
        if (!account.accountNumber().equals(accountNumber)
                && accountRepository.accountNumberExistsForAnotherAccount(accountNumber, accountId)) {
            throw new DuplicateAccountNumberException();
        }
        account.updateDetails(accountNumber, command.accountType());
        return AccountResult.from(accountRepository.save(account));
    }

    public void deactivate(UUID accountId) {
        var account = requiredAccountForUpdate(accountId);
        account.deactivate();
        accountRepository.save(account);
    }

    private Account requiredAccount(UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    private Account requiredAccountForUpdate(UUID accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    private String normalizeAccountNumber(String accountNumber) {
        return accountNumber == null ? null : accountNumber.trim();
    }
}
