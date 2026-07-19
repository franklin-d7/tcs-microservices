package com.tcs.bank.account.domain.model;

import com.tcs.bank.account.domain.exception.InsufficientFundsException;
import com.tcs.bank.account.domain.exception.InvalidAccountDataException;
import com.tcs.bank.account.domain.exception.MovementAlreadyReversedException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    @Test
    void allowsAWithdrawalThatLeavesTheBalanceAtExactlyZeroAndRejectsOnlyNegativeBalances() {
        var account = openedAccount("100.00");

        var debit = account.recordMovement(
                UUID.randomUUID(),
                Instant.parse("2026-07-18T10:15:30Z"),
                new BigDecimal("-40.00")
        );

        assertThat(debit.type()).isEqualTo(MovementType.DEBIT);
        assertThat(debit.kind()).isEqualTo(MovementKind.TRANSACTION);
        assertThat(debit.resultingBalance()).isEqualByComparingTo("60.00");
        assertThat(account.currentBalance()).isEqualByComparingTo("60.00");

        var withdrawalToZero = account.recordMovement(
                UUID.randomUUID(),
                Instant.parse("2026-07-18T10:16:30Z"),
                new BigDecimal("-60.00")
        );

        assertThat(withdrawalToZero.resultingBalance()).isEqualByComparingTo("0.00");
        assertThat(account.currentBalance()).isEqualByComparingTo("0.00");

        assertThatThrownBy(() -> account.recordMovement(
                UUID.randomUUID(),
                Instant.parse("2026-07-18T10:17:30Z"),
                new BigDecimal("-0.01")
        )).isInstanceOf(InsufficientFundsException.class)
                .hasMessage("Saldo no disponible");

        assertThat(account.currentBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    void reversesTransactionsWithAnAuditPreservingCompensationMovement() {
        var account = openedAccount("100.00");
        var credit = account.recordMovement(
                UUID.randomUUID(),
                Instant.parse("2026-07-18T10:15:30Z"),
                new BigDecimal("25.00")
        );

        var compensation = account.reverseMovement(
                credit,
                UUID.randomUUID(),
                Instant.parse("2026-07-18T10:16:30Z")
        );

        assertThat(credit.status()).isEqualTo(MovementStatus.REVERSED);
        assertThat(credit.reversalMovementId()).isEqualTo(compensation.id());
        assertThat(compensation.kind()).isEqualTo(MovementKind.REVERSAL);
        assertThat(compensation.type()).isEqualTo(MovementType.DEBIT);
        assertThat(compensation.value()).isEqualByComparingTo("-25.00");
        assertThat(compensation.reversalOfMovementId()).isEqualTo(credit.id());
        assertThat(account.currentBalance()).isEqualByComparingTo("100.00");

        assertThatThrownBy(() -> account.reverseMovement(
                credit,
                UUID.randomUUID(),
                Instant.parse("2026-07-18T10:17:30Z")
        )).isInstanceOf(MovementAlreadyReversedException.class);
    }

    @Test
    void booksAnOpeningMovementAndEnforcesTheAccountNumberLengthBoundary() {
        var account = Account.open(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "A".repeat(64),
                AccountType.SAVINGS,
                new BigDecimal("25.00")
        );

        var opening = account.recordOpeningMovement(UUID.randomUUID(), Instant.parse("2026-07-18T10:00:00Z"));

        assertThat(opening.kind()).isEqualTo(MovementKind.OPENING);
        assertThat(opening.resultingBalance()).isEqualByComparingTo("25.00");
        assertThat(account.currentBalance()).isEqualByComparingTo("25.00");
        assertThatThrownBy(() -> Account.open(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "A".repeat(65),
                AccountType.SAVINGS,
                BigDecimal.ZERO
        )).isInstanceOf(InvalidAccountDataException.class)
                .hasMessage("accountNumber must not exceed 64 characters.");
    }

    @Test
    void updatesAccountMetadataWithoutChangingItsOwner() {
        var ownerId = UUID.randomUUID();
        var account = Account.open(
                UUID.randomUUID(),
                ownerId,
                "ACC-100",
                AccountType.SAVINGS,
                BigDecimal.ZERO
        );

        account.updateDetails("ACC-200", AccountType.CHECKING);

        assertThat(account.customerId()).isEqualTo(ownerId);
        assertThat(account.accountNumber()).isEqualTo("ACC-200");
        assertThat(account.accountType()).isEqualTo(AccountType.CHECKING);
    }

    private Account openedAccount(String initialBalance) {
        var account = Account.open(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "ACC-" + UUID.randomUUID(),
                AccountType.SAVINGS,
                new BigDecimal(initialBalance)
        );
        account.recordOpeningMovement(UUID.randomUUID(), Instant.parse("2026-07-18T10:00:00Z"));
        return account;
    }
}
