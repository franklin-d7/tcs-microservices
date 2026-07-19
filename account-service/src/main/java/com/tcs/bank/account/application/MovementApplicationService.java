package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.exception.AccountNotFoundException;
import com.tcs.bank.account.domain.exception.MovementNotFoundException;
import com.tcs.bank.account.domain.model.Account;
import com.tcs.bank.account.domain.model.Movement;
import com.tcs.bank.account.domain.repository.AccountRepository;
import com.tcs.bank.account.domain.repository.MovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class MovementApplicationService {

    private final AccountRepository accountRepository;
    private final MovementRepository movementRepository;

    public MovementApplicationService(AccountRepository accountRepository, MovementRepository movementRepository) {
        this.accountRepository = accountRepository;
        this.movementRepository = movementRepository;
    }

    public MovementResult create(CreateMovementCommand command) {
        var account = requiredAccountForUpdate(command.accountId());
        var movement = account.recordMovement(UUID.randomUUID(), Instant.now(), command.value());
        var savedMovement = movementRepository.save(movement);
        accountRepository.save(account);
        return MovementResult.from(savedMovement);
    }

    @Transactional(readOnly = true)
    public MovementResult getById(UUID movementId) {
        return MovementResult.from(requiredMovement(movementId));
    }

    @Transactional(readOnly = true)
    public List<MovementResult> listByAccountId(UUID accountId) {
        return movementRepository.findByAccountId(accountId).stream()
                .map(MovementResult::from)
                .toList();
    }

    public MovementResult replace(UUID movementId, UpdateMovementCommand command) {
        var account = requiredAccountForUpdate(requiredMovementAccountId(movementId));
        var original = requiredMovement(movementId);

        var reversal = reverse(account, original);
        var replacement = reversal.account().recordMovement(UUID.randomUUID(), Instant.now(), command.value());
        var savedReplacement = movementRepository.save(replacement);
        accountRepository.save(reversal.account());
        return MovementResult.from(savedReplacement);
    }

    public MovementResult reverse(UUID movementId) {
        var account = requiredAccountForUpdate(requiredMovementAccountId(movementId));
        var original = requiredMovement(movementId);
        return MovementResult.from(reverse(account, original).compensation());
    }

    private Reversal reverse(Account account, Movement original) {
        var compensation = account.reverseMovement(original, UUID.randomUUID(), Instant.now());
        var savedCompensation = movementRepository.save(compensation);
        movementRepository.save(original);
        var savedAccount = accountRepository.save(account);
        return new Reversal(savedAccount, savedCompensation);
    }

    private Account requiredAccountForUpdate(UUID accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    private Movement requiredMovement(UUID movementId) {
        return movementRepository.findById(movementId)
                .orElseThrow(() -> new MovementNotFoundException(movementId));
    }

    private UUID requiredMovementAccountId(UUID movementId) {
        return movementRepository.findAccountIdByMovementId(movementId)
                .orElseThrow(() -> new MovementNotFoundException(movementId));
    }

    private record Reversal(Account account, Movement compensation) {
    }
}
