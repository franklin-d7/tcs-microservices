package com.tcs.bank.account.messaging;

import com.tcs.bank.customer.events.CustomerChangedEvent;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(prefix = "bank.customer-events.consumer", name = "enabled", havingValue = "true")
public class CustomerChangedEventConsumer {

    private final ObjectMapper objectMapper;
    private final CustomerChangedEventHandler eventHandler;

    public CustomerChangedEventConsumer(ObjectMapper objectMapper, CustomerChangedEventHandler eventHandler) {
        this.objectMapper = objectMapper;
        this.eventHandler = eventHandler;
    }

    @RabbitListener(queues = "${bank.customer-events.queue}")
    public void consume(Message message) {
        var event = objectMapper.readValue(message.getBody(), CustomerChangedEvent.class);
        eventHandler.handle(event);
    }
}
