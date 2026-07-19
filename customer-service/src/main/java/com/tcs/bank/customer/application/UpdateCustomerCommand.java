package com.tcs.bank.customer.application;

import com.tcs.bank.customer.domain.model.Gender;

public record UpdateCustomerCommand(
        String name,
        Gender gender,
        int age,
        String identification,
        String address,
        String phone,
        String rawPassword
) {

    @Override
    public String toString() {
        return "UpdateCustomerCommand[rawPassword=<redacted>]";
    }
}
