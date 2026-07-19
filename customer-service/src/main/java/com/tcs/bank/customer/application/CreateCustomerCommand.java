package com.tcs.bank.customer.application;

import com.tcs.bank.customer.domain.model.Gender;

public record CreateCustomerCommand(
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
        return "CreateCustomerCommand[rawPassword=<redacted>]";
    }
}
