package com.tcs.bank.customer.application;

import com.tcs.bank.customer.domain.model.Customer;
import com.tcs.bank.customer.domain.model.CustomerStatus;
import com.tcs.bank.customer.domain.model.Gender;

import java.util.UUID;

public record CustomerResult(
        UUID id,
        UUID customerIdentifier,
        String name,
        Gender gender,
        int age,
        String identification,
        String address,
        String phone,
        CustomerStatus status
) {

    public static CustomerResult from(Customer customer) {
        return new CustomerResult(
                customer.id(),
                customer.customerIdentifier(),
                customer.name(),
                customer.gender(),
                customer.age(),
                customer.identification(),
                customer.address(),
                customer.phone(),
                customer.status()
        );
    }
}
