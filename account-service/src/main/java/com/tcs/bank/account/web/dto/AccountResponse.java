package com.tcs.bank.account.web.dto;

import com.tcs.bank.account.application.AccountResult;
import com.tcs.bank.account.domain.model.AccountStatus;
import com.tcs.bank.account.domain.model.AccountType;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        UUID customerId,
        String accountNumber,
        AccountType accountType,
        BigDecimal initialBalance,
        BigDecimal currentBalance,
        AccountStatus status,
        Long version
) {

    public static AccountResponse from(AccountResult account) {
        return new AccountResponse(
                account.id(),
                account.customerId(),
                account.accountNumber(),
                account.accountType(),
                account.initialBalance(),
                account.currentBalance(),
                account.status(),
                account.version()
        );
    }
}
