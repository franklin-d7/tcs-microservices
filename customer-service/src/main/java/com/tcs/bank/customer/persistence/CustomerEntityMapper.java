package com.tcs.bank.customer.persistence;

import com.tcs.bank.customer.domain.model.Customer;
import com.tcs.bank.customer.persistence.entity.CustomerEntity;
import org.springframework.stereotype.Component;

@Component
public class CustomerEntityMapper {

    public CustomerEntity toEntity(Customer customer) {
        return new CustomerEntity(
                customer.id(),
                customer.customerIdentifier(),
                customer.name(),
                customer.gender(),
                customer.age(),
                customer.identification(),
                customer.address(),
                customer.phone(),
                customer.passwordHash(),
                customer.status(),
                customer.version()
        );
    }

    public Customer toDomain(CustomerEntity entity) {
        return Customer.reconstitute(
                entity.getId(),
                entity.getCustomerIdentifier(),
                entity.getName(),
                entity.getGender(),
                entity.getAge(),
                entity.getIdentification(),
                entity.getAddress(),
                entity.getPhone(),
                entity.getPasswordHash(),
                entity.getStatus(),
                entity.getVersion()
        );
    }
}
