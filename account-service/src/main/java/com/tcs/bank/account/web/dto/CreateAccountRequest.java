package com.tcs.bank.account.web.dto;

import com.tcs.bank.account.application.CreateAccountCommand;
import com.tcs.bank.account.domain.model.AccountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateAccountRequest(
        @NotNull UUID customerId,
        @NotBlank @Size(max = 64) String accountNumber,
        @NotNull AccountType accountType,
        @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal initialBalance
) {

    public CreateAccountCommand toCommand() {
        return new CreateAccountCommand(customerId, accountNumber, accountType, initialBalance);
    }
}
