package com.tcs.bank.account.web.dto;

import com.tcs.bank.account.application.UpdateAccountCommand;
import com.tcs.bank.account.domain.model.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateAccountRequest(
        @NotBlank @Size(max = 64) String accountNumber,
        @NotNull AccountType accountType
) {

    public UpdateAccountCommand toCommand() {
        return new UpdateAccountCommand(accountNumber, accountType);
    }
}
