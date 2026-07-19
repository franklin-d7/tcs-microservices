package com.tcs.bank.customer.messaging.outbox;

import com.tcs.bank.customer.domain.model.Customer;
import com.tcs.bank.customer.domain.model.CustomerStatus;
import com.tcs.bank.customer.domain.model.Gender;
import com.tcs.bank.customer.events.CustomerChangedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@JsonTest
@ActiveProfiles("test")
class CustomerOutboxTest {

    private static final UUID INTERNAL_CUSTOMER_ID = UUID.fromString("3e991ed4-6ea0-4b0a-8594-0ef994b51420");
    private static final UUID CUSTOMER_IDENTIFIER = UUID.fromString("2f51a2e7-e3e7-479a-8215-8e38f050c5ef");

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void storesTheVersionedIntegrationPayloadWithoutCredentialsOrTheInternalPersonId() throws Exception {
        var outboxEventRepository = mock(CustomerOutboxEventJpaRepository.class);
        var customerOutbox = new CustomerOutbox(outboxEventRepository, objectMapper);

        customerOutbox.append(Customer.reconstitute(
                INTERNAL_CUSTOMER_ID,
                CUSTOMER_IDENTIFIER,
                "Ada Lovelace",
                Gender.FEMALE,
                36,
                "ID-123",
                "1 Analytical Engine Way",
                "555-0100",
                "secret-password-hash",
                CustomerStatus.ACTIVE,
                7L
        ));

        var eventCaptor = ArgumentCaptor.forClass(CustomerOutboxEventEntity.class);
        verify(outboxEventRepository).save(eventCaptor.capture());

        var storedEvent = eventCaptor.getValue();
        var payload = objectMapper.readValue(storedEvent.getPayload(), CustomerChangedEvent.class);
        assertThat(storedEvent.getCustomerId()).isEqualTo(CUSTOMER_IDENTIFIER);
        assertThat(storedEvent.getAggregateVersion()).isEqualTo(7L);
        assertThat(payload.customerId()).isEqualTo(CUSTOMER_IDENTIFIER);
        assertThat(payload.aggregateVersion()).isEqualTo(7L);
        assertThat(payload.status()).isEqualTo("ACTIVE");
        assertThat(storedEvent.getPayload())
                .doesNotContain("secret-password-hash")
                .doesNotContain(INTERNAL_CUSTOMER_ID.toString());
    }
}
