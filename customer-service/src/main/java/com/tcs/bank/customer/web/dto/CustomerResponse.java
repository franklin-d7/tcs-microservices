package com.tcs.bank.customer.web.dto;

import com.tcs.bank.customer.application.CustomerResult;
import com.tcs.bank.customer.domain.model.CustomerStatus;
import com.tcs.bank.customer.domain.model.Gender;

import java.util.UUID;

public record CustomerResponse(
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

    public static CustomerResponse from(CustomerResult customer) {
        return new CustomerResponse(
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
