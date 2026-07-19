package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.model.Account;
import com.tcs.bank.account.domain.model.AccountStatus;
import com.tcs.bank.account.domain.model.AccountType;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountResult(
        UUID id,
        UUID customerId,
        String accountNumber,
        AccountType accountType,
        BigDecimal initialBalance,
        BigDecimal currentBalance,
        AccountStatus status,
        Long version
) {

    public static AccountResult from(Account account) {
        return new AccountResult(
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
