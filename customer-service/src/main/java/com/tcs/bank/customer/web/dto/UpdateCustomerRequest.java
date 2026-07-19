package com.tcs.bank.customer.web.dto;

import com.tcs.bank.customer.application.UpdateCustomerCommand;
import com.tcs.bank.customer.domain.model.Gender;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateCustomerRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull Gender gender,
        @NotNull @Min(0) @Max(150) Integer age,
        @NotBlank @Size(max = 64) String identification,
        @NotBlank @Size(max = 255) String address,
        @NotBlank @Size(max = 40) String phone,
        @Size(max = 72) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String password
) {

    public UpdateCustomerCommand toCommand() {
        return new UpdateCustomerCommand(name, gender, age, identification, address, phone, password);
    }

    @Override
    public String toString() {
        return "UpdateCustomerRequest[password=<redacted>]";
    }
}
