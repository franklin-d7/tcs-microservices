package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.model.AccountType;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateAccountCommand(
        UUID customerId,
        String accountNumber,
        AccountType accountType,
        BigDecimal initialBalance
) {
}
