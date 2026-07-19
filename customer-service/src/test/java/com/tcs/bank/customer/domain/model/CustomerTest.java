package com.tcs.bank.customer.domain.model;

import com.tcs.bank.customer.domain.exception.InvalidCustomerDataException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CustomerTest {

    @Test
    void registersAnActiveCustomerThatInheritsPersonalData() {
        var customer = customer("encoded-password");

        assertThat(customer.id()).isNotNull();
        assertThat(customer.customerIdentifier()).isNotNull();
        assertThat(customer.name()).isEqualTo("Ada Lovelace");
        assertThat(customer.gender()).isEqualTo(Gender.FEMALE);
        assertThat(customer.age()).isEqualTo(36);
        assertThat(customer.identification()).isEqualTo("ID-123");
        assertThat(customer.address()).isEqualTo("1 Analytical Engine Way");
        assertThat(customer.phone()).isEqualTo("555-0100");
        assertThat(customer.status()).isEqualTo(CustomerStatus.ACTIVE);
    }

    @Test
    void deactivationPreservesTheCustomerAndIsIdempotent() {
        var customer = customer("encoded-password");

        customer.deactivate();
        customer.deactivate();

        assertThat(customer.status()).isEqualTo(CustomerStatus.INACTIVE);
        assertThat(customer.id()).isNotNull();
    }

    @Test
    void rejectsAnAgeOutsideTheDomainRange() {
        assertThatThrownBy(() -> Customer.register(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Ada Lovelace",
                Gender.FEMALE,
                151,
                "ID-123",
                "1 Analytical Engine Way",
                "555-0100",
                "encoded-password"
        )).isInstanceOf(InvalidCustomerDataException.class)
                .hasMessage("age must be between 0 and 150.");
    }

    @Test
    void updatesPersonalDataAtTheDomainAgeBoundariesWithoutChangingThePasswordWhenItIsOmitted() {
        var customer = customer("encoded-password");

        customer.updatePersonalDetails(
                "  Grace Hopper  ",
                Gender.FEMALE,
                0,
                "  ID-456  ",
                "  2 Compiler Street  ",
                " 555-0200 ",
                null
        );

        assertThat(customer.name()).isEqualTo("Grace Hopper");
        assertThat(customer.age()).isZero();
        assertThat(customer.identification()).isEqualTo("ID-456");
        assertThat(customer.address()).isEqualTo("2 Compiler Street");
        assertThat(customer.phone()).isEqualTo("555-0200");
        assertThat(customer.passwordHash()).isEqualTo("encoded-password");

        customer.updatePersonalDetails(
                "Grace Hopper",
                Gender.FEMALE,
                150,
                "ID-456",
                "2 Compiler Street",
                "555-0200",
                "rotated-password"
        );

        assertThat(customer.age()).isEqualTo(150);
        assertThat(customer.passwordHash()).isEqualTo("rotated-password");
    }

    private Customer customer(String passwordHash) {
        return Customer.register(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Ada Lovelace",
                Gender.FEMALE,
                36,
                "ID-123",
                "1 Analytical Engine Way",
                "555-0100",
                passwordHash
        );
    }
}
