package com.tcs.bank.customer.persistence;

import com.tcs.bank.customer.application.CreateCustomerCommand;
import com.tcs.bank.customer.application.CustomerApplicationService;
import com.tcs.bank.customer.application.UpdateCustomerCommand;
import com.tcs.bank.customer.domain.exception.DuplicateIdentificationException;
import com.tcs.bank.customer.domain.model.CustomerStatus;
import com.tcs.bank.customer.domain.model.Gender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class CustomerPostgresIntegrationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgres:17-alpine")
    );

    @Autowired
    private CustomerApplicationService customerApplicationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void persistsTheCustomerWithFlywayAndProtectsIdentificationUniqueness() {
        var customer = customerApplicationService.create(command("ID-987"));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM customer WHERE id = ?",
                Integer.class,
                customer.id()
        )).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT password_hash FROM customer WHERE id = ?",
                String.class,
                customer.id()
        )).startsWith("$2").doesNotContain("safe-password");

        customerApplicationService.update(customer.id(), new UpdateCustomerCommand(
                "Grace Hopper",
                Gender.FEMALE,
                36,
                "ID-987",
                "1 Analytical Engine Way",
                "555-0100",
                null
        ));

        customerApplicationService.deactivate(customer.id());

        assertThat(customerApplicationService.getById(customer.id()).status()).isEqualTo(CustomerStatus.INACTIVE);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM customer WHERE id = ?",
                String.class,
                customer.id()
        )).isEqualTo("INACTIVE");
        assertThat(jdbcTemplate.queryForList(
                "SELECT aggregate_version FROM customer_outbox_event ORDER BY occurred_at, event_id",
                Long.class
        )).containsExactly(0L, 1L, 2L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT payload FROM customer_outbox_event ORDER BY occurred_at, event_id LIMIT 1",
                String.class
        )).doesNotContain("safe-password").contains("customerId");

        assertThatThrownBy(() -> customerApplicationService.create(command("ID-987")))
                .isInstanceOf(DuplicateIdentificationException.class);
    }

    private CreateCustomerCommand command(String identification) {
        return new CreateCustomerCommand(
                "Ada Lovelace",
                Gender.FEMALE,
                36,
                identification,
                "1 Analytical Engine Way",
                "555-0100",
                "safe-password"
        );
    }
}
