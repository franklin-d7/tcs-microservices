package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.model.Account;
import com.tcs.bank.account.domain.model.AccountStatus;
import com.tcs.bank.account.domain.model.AccountType;
import com.tcs.bank.account.domain.model.Movement;
import com.tcs.bank.account.domain.model.MovementKind;
import com.tcs.bank.account.domain.repository.AccountRepository;
import com.tcs.bank.account.domain.repository.MovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportApplicationServiceTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("3e991ed4-6ea0-4b0a-8594-0ef994b51420");
    private static final UUID FIRST_ACCOUNT_ID = UUID.fromString("2f51a2e7-e3e7-479a-8215-8e38f050c5ef");
    private static final UUID SECOND_ACCOUNT_ID = UUID.fromString("7a2b2d7e-e3e7-479a-8215-8e38f050c5ef");
    private static final UUID THIRD_ACCOUNT_ID = UUID.fromString("8b3c3e7e-e3e7-479a-8215-8e38f050c5ef");

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private MovementRepository movementRepository;

    @Test
    void groupsOneBulkRangeQueryByAccountAndKeepsAccountsWithoutMovements() {
        var from = LocalDate.parse("2026-07-01");
        var to = LocalDate.parse("2026-07-31");
        var fromInclusive = Instant.parse("2026-07-01T00:00:00Z");
        var toExclusive = Instant.parse("2026-08-01T00:00:00Z");
        var firstMovement = movement(FIRST_ACCOUNT_ID, "2026-07-10T08:00:00Z", "10.00", "110.00");
        var secondAccountMovement = movement(SECOND_ACCOUNT_ID, "2026-07-10T08:30:00Z", "5.00", "55.00");
        var thirdMovement = movement(FIRST_ACCOUNT_ID, "2026-07-10T09:00:00Z", "-20.00", "90.00");

        when(accountRepository.findByCustomerId(CUSTOMER_ID)).thenReturn(List.of(
                account(FIRST_ACCOUNT_ID, "ACC-100", "90.00"),
                account(SECOND_ACCOUNT_ID, "ACC-200", "55.00"),
                account(THIRD_ACCOUNT_ID, "ACC-300", "50.00")
        ));
        when(movementRepository.findByAccountIdsWithin(
                List.of(FIRST_ACCOUNT_ID, SECOND_ACCOUNT_ID, THIRD_ACCOUNT_ID),
                fromInclusive,
                toExclusive
        )).thenReturn(List.of(firstMovement, secondAccountMovement, thirdMovement));
        when(movementRepository.findResultingBalancesBefore(
                List.of(FIRST_ACCOUNT_ID, SECOND_ACCOUNT_ID, THIRD_ACCOUNT_ID),
                fromInclusive
        )).thenReturn(Map.of(
                FIRST_ACCOUNT_ID, new BigDecimal("100.00"),
                SECOND_ACCOUNT_ID, new BigDecimal("50.00")
        ));
        when(movementRepository.findResultingBalancesBefore(
                List.of(FIRST_ACCOUNT_ID, SECOND_ACCOUNT_ID, THIRD_ACCOUNT_ID),
                toExclusive
        )).thenReturn(Map.of(
                FIRST_ACCOUNT_ID, new BigDecimal("90.00"),
                SECOND_ACCOUNT_ID, new BigDecimal("55.00")
        ));

        var service = new ReportApplicationService(accountRepository, movementRepository);
        var report = service.report(CUSTOMER_ID, from, to);

        assertThat(report.accounts()).hasSize(3);
        assertThat(report.accounts().getFirst().movements())
                .extracting(MovementResult::id)
                .containsExactly(firstMovement.id(), thirdMovement.id());
        assertThat(report.accounts().get(1).movements())
                .extracting(MovementResult::id)
                .containsExactly(secondAccountMovement.id());
        assertThat(report.accounts().get(2).movements()).isEmpty();
        assertThat(report.accounts().getFirst().openingBalance()).isEqualByComparingTo("100.00");
        assertThat(report.accounts().getFirst().closingBalance()).isEqualByComparingTo("90.00");
        assertThat(report.accounts().getFirst().balance()).isEqualByComparingTo("90.00");
        assertThat(report.accounts().get(2).openingBalance()).isEqualByComparingTo("0.00");
        assertThat(report.accounts().get(2).closingBalance()).isEqualByComparingTo("0.00");
        verify(movementRepository, times(1)).findByAccountIdsWithin(
                List.of(FIRST_ACCOUNT_ID, SECOND_ACCOUNT_ID, THIRD_ACCOUNT_ID),
                fromInclusive,
                toExclusive
        );
        verify(movementRepository, times(1)).findResultingBalancesBefore(
                List.of(FIRST_ACCOUNT_ID, SECOND_ACCOUNT_ID, THIRD_ACCOUNT_ID),
                fromInclusive
        );
        verify(movementRepository, times(1)).findResultingBalancesBefore(
                List.of(FIRST_ACCOUNT_ID, SECOND_ACCOUNT_ID, THIRD_ACCOUNT_ID),
                toExclusive
        );
    }

    @Test
    void ignoresTheCurrentBalanceAndAMovementAfterTheReportEndWhenCalculatingClosingBalance() {
        var from = LocalDate.parse("2026-07-01");
        var to = LocalDate.parse("2026-07-31");
        var fromInclusive = Instant.parse("2026-07-01T00:00:00Z");
        var toExclusive = Instant.parse("2026-08-01T00:00:00Z");
        var openingMovement = movement(FIRST_ACCOUNT_ID, "2026-06-30T23:59:59Z", "100.00", "100.00");
        var inRangeMovement = movement(FIRST_ACCOUNT_ID, "2026-07-15T12:00:00Z", "-25.00", "75.00");
        var afterRangeMovement = movement(FIRST_ACCOUNT_ID, "2026-08-01T00:00:00Z", "50.00", "125.00");

        when(accountRepository.findByCustomerId(CUSTOMER_ID)).thenReturn(List.of(
                account(FIRST_ACCOUNT_ID, "ACC-100", "125.00")
        ));
        when(movementRepository.findByAccountIdsWithin(
                List.of(FIRST_ACCOUNT_ID),
                fromInclusive,
                toExclusive
        )).thenReturn(List.of(inRangeMovement));
        when(movementRepository.findResultingBalancesBefore(List.of(FIRST_ACCOUNT_ID), fromInclusive))
                .thenReturn(Map.of(FIRST_ACCOUNT_ID, openingMovement.resultingBalance()));
        when(movementRepository.findResultingBalancesBefore(List.of(FIRST_ACCOUNT_ID), toExclusive))
                .thenReturn(Map.of(FIRST_ACCOUNT_ID, inRangeMovement.resultingBalance()));

        var service = new ReportApplicationService(accountRepository, movementRepository);
        var report = service.report(CUSTOMER_ID, from, to);

        assertThat(afterRangeMovement.resultingBalance()).isEqualByComparingTo("125.00");
        assertThat(report.accounts().getFirst().openingBalance()).isEqualByComparingTo("100.00");
        assertThat(report.accounts().getFirst().closingBalance()).isEqualByComparingTo("75.00");
        assertThat(report.accounts().getFirst().closingBalance())
                .isNotEqualByComparingTo(afterRangeMovement.resultingBalance());
        assertThat(report.accounts().getFirst().balance()).isEqualByComparingTo("75.00");
        assertThat(report.accounts().getFirst().movements())
                .extracting(MovementResult::id)
                .containsExactly(inRangeMovement.id());
        verify(movementRepository).findResultingBalancesBefore(List.of(FIRST_ACCOUNT_ID), toExclusive);
    }

    private Account account(UUID accountId, String accountNumber, String balance) {
        return Account.reconstitute(
                accountId,
                CUSTOMER_ID,
                accountNumber,
                AccountType.SAVINGS,
                new BigDecimal(balance),
                new BigDecimal(balance),
                AccountStatus.ACTIVE,
                0L
        );
    }

    private Movement movement(UUID accountId, String occurredAt, String value, String resultingBalance) {
        return Movement.book(
                UUID.randomUUID(),
                accountId,
                Instant.parse(occurredAt),
                MovementKind.TRANSACTION,
                new BigDecimal(value),
                new BigDecimal(resultingBalance),
                null
        );
    }
}
