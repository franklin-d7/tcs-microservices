package com.tcs.bank.account.web.dto;

import com.tcs.bank.account.application.AccountReportResult;
import com.tcs.bank.account.domain.model.AccountStatus;
import com.tcs.bank.account.domain.model.AccountType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AccountReportResponse(
        UUID accountId,
        String accountNumber,
        AccountType accountType,
        AccountStatus status,
        BigDecimal openingBalance,
        BigDecimal closingBalance,
        BigDecimal balance,
        List<MovementResponse> movements
) {

    public static AccountReportResponse from(AccountReportResult account) {
        return new AccountReportResponse(
                account.accountId(),
                account.accountNumber(),
                account.accountType(),
                account.status(),
                account.openingBalance(),
                account.closingBalance(),
                account.balance(),
                account.movements().stream().map(MovementResponse::from).toList()
        );
    }
}
