package com.tcs.bank.account.web.dto;

import com.tcs.bank.account.application.CreateMovementCommand;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateMovementRequest(
        @NotNull UUID accountId,
        @NotNull @Digits(integer = 17, fraction = 2) BigDecimal value
) {

    public CreateMovementCommand toCommand() {
        return new CreateMovementCommand(accountId, value);
    }
}
