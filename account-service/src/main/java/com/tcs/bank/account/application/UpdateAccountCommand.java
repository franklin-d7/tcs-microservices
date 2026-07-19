package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.model.AccountType;

public record UpdateAccountCommand(String accountNumber, AccountType accountType) {
}
