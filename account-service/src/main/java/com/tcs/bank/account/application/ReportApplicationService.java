package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.exception.InvalidReportRangeException;
import com.tcs.bank.account.domain.model.Account;
import com.tcs.bank.account.domain.repository.AccountRepository;
import com.tcs.bank.account.domain.repository.MovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ReportApplicationService {

    private static final String REPORT_TIME_ZONE = "UTC";
    private static final BigDecimal ZERO_BALANCE = BigDecimal.ZERO.setScale(2);

    private final AccountRepository accountRepository;
    private final MovementRepository movementRepository;

    public ReportApplicationService(AccountRepository accountRepository, MovementRepository movementRepository) {
        this.accountRepository = accountRepository;
        this.movementRepository = movementRepository;
    }

    public CustomerReportResult report(UUID customerId, LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new InvalidReportRangeException();
        }
        var fromInclusive = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        var toExclusive = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        var customerAccounts = accountRepository.findByCustomerId(customerId);
        var accountIds = customerAccounts.stream().map(account -> account.id()).toList();
        var movementsByAccountId = movementsGroupedByAccount(accountIds, fromInclusive, toExclusive);
        var openingBalancesByAccountId = balancesByAccountId(accountIds, fromInclusive);
        var closingBalancesByAccountId = balancesByAccountId(accountIds, toExclusive);
        List<AccountReportResult> accounts = customerAccounts.stream()
                .map(account -> accountReport(
                        account,
                        movementsByAccountId.getOrDefault(account.id(), List.of()),
                        openingBalancesByAccountId,
                        closingBalancesByAccountId
                ))
                .toList();
        return new CustomerReportResult(customerId, from, to, REPORT_TIME_ZONE, accounts);
    }

    private AccountReportResult accountReport(
            Account account,
            List<MovementResult> movements,
            Map<UUID, BigDecimal> openingBalancesByAccountId,
            Map<UUID, BigDecimal> closingBalancesByAccountId
    ) {
        var openingBalance = openingBalancesByAccountId.getOrDefault(account.id(), ZERO_BALANCE);
        var closingBalance = closingBalancesByAccountId.getOrDefault(account.id(), openingBalance);
        return AccountReportResult.from(account, openingBalance, closingBalance, movements);
    }

    private Map<UUID, List<MovementResult>> movementsGroupedByAccount(
            List<UUID> accountIds,
            Instant fromInclusive,
            Instant toExclusive
    ) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }

        var movementsByAccountId = new HashMap<UUID, List<MovementResult>>();
        for (var movement : movementRepository.findByAccountIdsWithin(accountIds, fromInclusive, toExclusive)) {
            movementsByAccountId
                    .computeIfAbsent(movement.accountId(), ignored -> new ArrayList<>())
                    .add(MovementResult.from(movement));
        }
        return movementsByAccountId;
    }

    private Map<UUID, BigDecimal> balancesByAccountId(List<UUID> accountIds, Instant boundaryExclusive) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }
        return movementRepository.findResultingBalancesBefore(accountIds, boundaryExclusive);
    }
}
