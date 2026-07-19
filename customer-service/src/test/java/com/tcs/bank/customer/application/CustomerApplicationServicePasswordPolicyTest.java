package com.tcs.bank.customer.application;

import com.tcs.bank.customer.domain.exception.InvalidCustomerPasswordException;
import com.tcs.bank.customer.domain.model.Customer;
import com.tcs.bank.customer.domain.model.Gender;
import com.tcs.bank.customer.domain.repository.CustomerRepository;
import com.tcs.bank.customer.messaging.outbox.CustomerOutbox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerApplicationServicePasswordPolicyTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("a373a19e-8d01-4162-acd1-9d17fe6c8a56");

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CustomerOutbox customerOutbox;

    private CustomerApplicationService customerApplicationService;

    @BeforeEach
    void setUp() {
        customerApplicationService = new CustomerApplicationService(customerRepository, passwordEncoder, customerOutbox);
    }

    @Test
    void rejectsAnOversizedUnicodePasswordBeforeEncodingOnCreate() {
        when(customerRepository.identificationExists("ID-123")).thenReturn(false);

        assertThatThrownBy(() -> customerApplicationService.create(createCommand("é".repeat(37))))
                .isInstanceOf(InvalidCustomerPasswordException.class);

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void rejectsAnOversizedUnicodePasswordBeforeEncodingOnUpdate() {
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(existingCustomer()));

        assertThatThrownBy(() -> customerApplicationService.update(CUSTOMER_ID, updateCommand("é".repeat(37))))
                .isInstanceOf(InvalidCustomerPasswordException.class);

        verifyNoInteractions(passwordEncoder);
    }

    private CreateCustomerCommand createCommand(String password) {
        return new CreateCustomerCommand(
                "Ada Lovelace",
                Gender.FEMALE,
                36,
                "ID-123",
                "1 Analytical Engine Way",
                "555-0100",
                password
        );
    }

    private UpdateCustomerCommand updateCommand(String password) {
        return new UpdateCustomerCommand(
                "Ada Lovelace",
                Gender.FEMALE,
                36,
                "ID-123",
                "1 Analytical Engine Way",
                "555-0100",
                password
        );
    }

    private Customer existingCustomer() {
        return Customer.register(
                CUSTOMER_ID,
                UUID.randomUUID(),
                "Ada Lovelace",
                Gender.FEMALE,
                36,
                "ID-123",
                "1 Analytical Engine Way",
                "555-0100",
                "encoded-password"
        );
    }
}
