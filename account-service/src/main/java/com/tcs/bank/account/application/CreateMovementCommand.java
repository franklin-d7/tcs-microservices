package com.tcs.bank.account.application;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateMovementCommand(UUID accountId, BigDecimal value) {
}
