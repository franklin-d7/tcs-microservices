package com.tcs.bank.customer.messaging.outbox;

import com.tcs.bank.customer.messaging.CustomerEventsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@ConditionalOnProperty(prefix = "bank.customer-events.publisher", name = "enabled", havingValue = "true")
public class CustomerOutboxPublicationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomerOutboxPublicationService.class);

    private final CustomerOutboxEventJpaRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final CustomerEventsProperties properties;

    public CustomerOutboxPublicationService(
            CustomerOutboxEventJpaRepository outboxEventRepository,
            RabbitTemplate rabbitTemplate,
            CustomerEventsProperties properties
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    /**
     * Holds row locks until the broker confirms each publication. A process crash after a broker
     * confirmation and before this transaction commits can publish the same event again, so the
     * downstream contract is deliberately at-least-once.
     */
    @Transactional
    public void publishPendingEvents() {
        var pendingEvents = outboxEventRepository.lockNextUnpublished(properties.publisher().batchSize());
        for (var pendingEvent : pendingEvents) {
            try {
                publish(pendingEvent);
                pendingEvent.markPublished(Instant.now());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                pendingEvent.markFailed("Publication interrupted.");
                return;
            } catch (ExecutionException | TimeoutException | RuntimeException exception) {
                pendingEvent.markFailed(exception.getMessage());
                LOGGER.warn("Customer outbox event {} was not published and will be retried.", pendingEvent.getEventId(), exception);
            }
        }
    }

    private void publish(CustomerOutboxEventEntity pendingEvent)
            throws InterruptedException, ExecutionException, TimeoutException {
        var message = MessageBuilder.withBody(pendingEvent.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .build();
        var correlationData = new CorrelationData(pendingEvent.getEventId().toString());

        rabbitTemplate.send(properties.exchange(), properties.routingKey(), message, correlationData);

        var confirm = correlationData.getFuture().get(
                properties.publisher().confirmTimeout().toMillis(),
                TimeUnit.MILLISECONDS
        );
        if (!confirm.ack()) {
            throw new IllegalStateException("RabbitMQ rejected the customer event: " + confirm.reason());
        }
        if (correlationData.getReturned() != null) {
            throw new IllegalStateException("RabbitMQ returned the customer event because no route was available.");
        }
    }
}
