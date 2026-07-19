package com.tcs.bank.account.persistence;

import com.tcs.bank.account.application.AccountApplicationService;
import com.tcs.bank.account.application.CreateAccountCommand;
import com.tcs.bank.account.application.CreateMovementCommand;
import com.tcs.bank.account.application.MovementApplicationService;
import com.tcs.bank.account.application.ReportApplicationService;
import com.tcs.bank.account.application.UpdateAccountCommand;
import com.tcs.bank.account.domain.exception.InsufficientFundsException;
import com.tcs.bank.account.domain.model.Movement;
import com.tcs.bank.account.domain.model.AccountType;
import com.tcs.bank.account.domain.model.MovementStatus;
import com.tcs.bank.account.domain.repository.MovementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class AccountPostgresIntegrationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgres:17-alpine")
    );

    @Autowired
    private AccountApplicationService accountApplicationService;

    @Autowired
    private MovementApplicationService movementApplicationService;

    @Autowired
    private ReportApplicationService reportApplicationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MovementRepository movementRepository;

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void persistsOpeningTransactionsAndReversalsWithFlyway() {
        var account = createAccount("100.00");
        var debit = movementApplicationService.create(new CreateMovementCommand(account.id(), new BigDecimal("-30.00")));
        var compensation = movementApplicationService.reverse(debit.id());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT current_balance FROM account WHERE id = ?",
                BigDecimal.class,
                account.id()
        )).isEqualByComparingTo("100.00");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM movement WHERE id = ?",
                String.class,
                debit.id()
        )).isEqualTo(MovementStatus.REVERSED.name());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT reversal_of_movement_id FROM movement WHERE id = ?",
                UUID.class,
                compensation.id()
        )).isEqualTo(debit.id());
        assertThat(movementApplicationService.listByAccountId(account.id())).hasSize(3);
    }

    @Test
    void replacesTransactionsThroughACompensationAndANewBookedMovement() {
        var account = createAccount("100.00");
        var debit = movementApplicationService.create(new CreateMovementCommand(account.id(), new BigDecimal("-30.00")));

        var replacement = movementApplicationService.replace(
                debit.id(),
                new com.tcs.bank.account.application.UpdateMovementCommand(new BigDecimal("-20.00"))
        );

        assertThat(replacement.id()).isNotEqualTo(debit.id());
        assertThat(replacement.value()).isEqualByComparingTo("-20.00");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT current_balance FROM account WHERE id = ?",
                BigDecimal.class,
                account.id()
        )).isEqualByComparingTo("80.00");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM movement WHERE id = ?",
                String.class,
                debit.id()
        )).isEqualTo(MovementStatus.REVERSED.name());
        assertThat(movementApplicationService.listByAccountId(account.id())).hasSize(4);
    }

    @Test
    void keepsTheAccountOwnerWhenUpdatingAccountMetadata() {
        var account = createAccount("100.00");

        var updated = accountApplicationService.update(
                account.id(),
                new UpdateAccountCommand("ACC-UPDATED-" + UUID.randomUUID(), AccountType.CHECKING)
        );

        assertThat(updated.customerId()).isEqualTo(account.customerId());
        assertThat(updated.accountType()).isEqualTo(AccountType.CHECKING);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT customer_id FROM account WHERE id = ?",
                UUID.class,
                account.id()
        )).isEqualTo(account.customerId());
    }

    @Test
    void loadsRangeMovementsForMultipleAccountsThroughTheBulkRepositoryMethod() {
        var firstAccount = createAccount("100.00");
        var secondAccount = createAccount("100.00");
        var excludedAccount = createAccount("100.00");
        var firstTransaction = movementApplicationService.create(
                new CreateMovementCommand(firstAccount.id(), new BigDecimal("10.00"))
        );
        var secondTransaction = movementApplicationService.create(
                new CreateMovementCommand(secondAccount.id(), new BigDecimal("-10.00"))
        );
        var requestedAccountIds = List.of(firstAccount.id(), secondAccount.id());

        List<Movement> movements = movementRepository.findByAccountIdsWithin(
                requestedAccountIds,
                Instant.now().minusSeconds(86_400),
                Instant.now().plusSeconds(86_400)
        );

        assertThat(movements).hasSize(4);
        assertThat(movements).allMatch(movement -> requestedAccountIds.contains(movement.accountId()));
        assertThat(movements).extracting(Movement::id)
                .contains(firstTransaction.id(), secondTransaction.id());
        assertThat(movements.stream().map(Movement::occurredAt).toList()).isSorted();
        assertThat(movements).noneMatch(movement -> movement.accountId().equals(excludedAccount.id()));
    }

    @Test
    void calculatesHistoricalReportBalancesWithoutIncludingAMovementAfterTheEndDate() {
        var account = createAccount("0.00");
        var beforeRange = insertBookedMovement(
                account.id(),
                "2026-06-30T23:59:59Z",
                "100.00",
                "100.00"
        );
        var inRange = insertBookedMovement(
                account.id(),
                "2026-07-15T12:00:00Z",
                "-25.00",
                "75.00"
        );
        var afterRange = insertBookedMovement(
                account.id(),
                "2026-08-01T00:00:00Z",
                "50.00",
                "125.00"
        );
        jdbcTemplate.update(
                "UPDATE account SET current_balance = ? WHERE id = ?",
                new BigDecimal("125.00"),
                account.id()
        );

        var report = reportApplicationService.report(
                account.customerId(),
                LocalDate.parse("2026-07-01"),
                LocalDate.parse("2026-07-31")
        );
        var reportAccount = report.accounts().getFirst();

        assertThat(reportAccount.openingBalance()).isEqualByComparingTo("100.00");
        assertThat(reportAccount.closingBalance()).isEqualByComparingTo("75.00");
        assertThat(reportAccount.closingBalance()).isNotEqualByComparingTo("125.00");
        assertThat(reportAccount.balance()).isEqualByComparingTo("75.00");
        assertThat(reportAccount.movements()).extracting(movement -> movement.id())
                .containsExactly(inRange);
        assertThat(reportAccount.movements()).extracting(movement -> movement.id())
                .doesNotContain(beforeRange, afterRange);
    }

    @Test
    void serializesSimultaneousDebitsSoOnlyOneCanConsumeTheAvailableFunds() throws Exception {
        var account = createAccount("100.00");
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<DebitOutcome> first = executor.submit(() -> debitAfterStart(account.id(), ready, start));
            Future<DebitOutcome> second = executor.submit(() -> debitAfterStart(account.id(), ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<DebitOutcome> outcomes = List.of(
                    first.get(15, TimeUnit.SECONDS),
                    second.get(15, TimeUnit.SECONDS)
            );

            assertThat(outcomes).containsExactlyInAnyOrder(DebitOutcome.SUCCESS, DebitOutcome.INSUFFICIENT_FUNDS);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT current_balance FROM account WHERE id = ?",
                    BigDecimal.class,
                    account.id()
            )).isEqualByComparingTo("25.00");
            assertThat(movementApplicationService.listByAccountId(account.id())).hasSize(2);
        } finally {
            executor.shutdownNow();
        }
    }

    private DebitOutcome debitAfterStart(UUID accountId, CountDownLatch ready, CountDownLatch start) {
        try {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent debit start signal timed out.");
            }
            movementApplicationService.create(new CreateMovementCommand(accountId, new BigDecimal("-75.00")));
            return DebitOutcome.SUCCESS;
        } catch (InsufficientFundsException exception) {
            return DebitOutcome.INSUFFICIENT_FUNDS;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrent debit was interrupted.", exception);
        }
    }

    private com.tcs.bank.account.application.AccountResult createAccount(String initialBalance) {
        var customerId = UUID.randomUUID();
        prepareActiveCustomerProjection(customerId);
        return accountApplicationService.create(new CreateAccountCommand(
                customerId,
                "ACC-" + UUID.randomUUID(),
                AccountType.SAVINGS,
                new BigDecimal(initialBalance)
        ));
    }

    private void prepareActiveCustomerProjection(UUID customerId) {
        jdbcTemplate.update(
                """
                        INSERT INTO customer_projection (
                            customer_id, name, identification, status, aggregate_version, updated_at
                        ) VALUES (?, ?, ?, ?, ?, ?)
                        """,
                customerId,
                "Customer " + customerId,
                "ID-" + customerId,
                "ACTIVE",
                0L,
                Timestamp.from(Instant.now())
        );
    }

    private UUID insertBookedMovement(
            UUID accountId,
            String occurredAt,
            String value,
            String resultingBalance
    ) {
        var movementId = UUID.randomUUID();
        var amount = new BigDecimal(value);
        jdbcTemplate.update(
                """
                        INSERT INTO movement (
                            id, account_id, occurred_at, movement_type, movement_kind, value,
                            resulting_balance, status, reversal_of_movement_id, reversal_movement_id
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                movementId,
                accountId,
                Timestamp.from(Instant.parse(occurredAt)),
                amount.signum() > 0 ? "CREDIT" : "DEBIT",
                "TRANSACTION",
                amount,
                new BigDecimal(resultingBalance),
                MovementStatus.BOOKED.name(),
                null,
                null
        );
        return movementId;
    }

    private enum DebitOutcome {
        SUCCESS,
        INSUFFICIENT_FUNDS
    }
}
