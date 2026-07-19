package com.tcs.bank.account.persistence.repository;

import java.math.BigDecimal;
import java.util.UUID;

public interface MovementBalanceSnapshot {

    UUID getAccountId();

    BigDecimal getResultingBalance();
}
