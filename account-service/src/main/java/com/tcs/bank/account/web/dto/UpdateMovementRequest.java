package com.tcs.bank.account.web.dto;

import com.tcs.bank.account.application.UpdateMovementCommand;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateMovementRequest(@NotNull @Digits(integer = 17, fraction = 2) BigDecimal value) {

    public UpdateMovementCommand toCommand() {
        return new UpdateMovementCommand(value);
    }
}
