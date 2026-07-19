package com.tcs.bank.account.messaging;

import com.tcs.bank.customer.events.CustomerChangedEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class CustomerChangedEventMessagingIntegrationTest {

    private static final String EXCHANGE = "bank.customer.events";
    private static final String ROUTING_KEY = "customer.changed.v1";
    private static final UUID CUSTOMER_ID = UUID.fromString("2f51a2e7-e3e7-479a-8215-8e38f050c5ef");

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgres:17-alpine")
    );

    @Container
    private static final RabbitMQContainer RABBIT_MQ = new RabbitMQContainer(
            DockerImageName.parse("rabbitmq:4-management")
    );

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RabbitListenerEndpointRegistry rabbitListenerEndpointRegistry;

    @DynamicPropertySource
    static void configureInfrastructure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.rabbitmq.host", RABBIT_MQ::getHost);
        registry.add("spring.rabbitmq.port", RABBIT_MQ::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBIT_MQ::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBIT_MQ::getAdminPassword);
        registry.add("bank.customer-events.consumer.enabled", () -> true);
    }

    @Test
    void projectsTheLatestEventAndIgnoresDuplicateAndOutOfOrderDeliveries() {
        var latestEvent = event(UUID.randomUUID(), 2L, "Grace Hopper", "ACTIVE");
        send(latestEvent);
        send(latestEvent);

        assertThat(awaitUntil(() -> inboxCount() == 1 && projectedVersion() == 2L)).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT name FROM customer_projection WHERE customer_id = ?",
                String.class,
                CUSTOMER_ID
        )).isEqualTo("Grace Hopper");

        send(event(UUID.randomUUID(), 1L, "Ada Lovelace", "INACTIVE"));

        assertThat(awaitUntil(() -> inboxCount() == 2)).isTrue();
        assertThat(projectedVersion()).isEqualTo(2L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM customer_projection WHERE customer_id = ?",
                String.class,
                CUSTOMER_ID
        )).isEqualTo("ACTIVE");
    }

    @AfterEach
    void stopListenerBeforeRabbitMqIsTornDown() {
        rabbitListenerEndpointRegistry.stop();
    }

    private CustomerChangedEvent event(UUID eventId, long aggregateVersion, String name, String status) {
        return new CustomerChangedEvent(
                eventId,
                CustomerChangedEvent.CURRENT_SCHEMA_VERSION,
                CUSTOMER_ID,
                name,
                "ID-123",
                status,
                aggregateVersion,
                Instant.now()
        );
    }

    private void send(CustomerChangedEvent event) {
        var message = MessageBuilder.withBody(objectMapper.writeValueAsBytes(event))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .build();
        rabbitTemplate.send(EXCHANGE, ROUTING_KEY, message);
    }

    private int inboxCount() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM customer_event_inbox", Integer.class);
    }

    private long projectedVersion() {
        return jdbcTemplate.queryForObject(
                "SELECT aggregate_version FROM customer_projection WHERE customer_id = ?",
                Long.class,
                CUSTOMER_ID
        );
    }

    private boolean awaitUntil(BooleanSupplier condition) {
        var deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return condition.getAsBoolean();
    }
}
