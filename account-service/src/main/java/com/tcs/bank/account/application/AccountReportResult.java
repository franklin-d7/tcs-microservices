package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.model.Account;
import com.tcs.bank.account.domain.model.AccountStatus;
import com.tcs.bank.account.domain.model.AccountType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AccountReportResult(
        UUID accountId,
        String accountNumber,
        AccountType accountType,
        AccountStatus status,
        BigDecimal openingBalance,
        BigDecimal closingBalance,
        BigDecimal balance,
        List<MovementResult> movements
) {

    public static AccountReportResult from(
            Account account,
            BigDecimal openingBalance,
            BigDecimal closingBalance,
            List<MovementResult> movements
    ) {
        return new AccountReportResult(
                account.id(),
                account.accountNumber(),
                account.accountType(),
                account.status(),
                openingBalance,
                closingBalance,
                closingBalance,
                movements
        );
    }
}
