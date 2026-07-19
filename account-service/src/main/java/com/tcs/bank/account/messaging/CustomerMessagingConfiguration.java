package com.tcs.bank.account.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@EnableConfigurationProperties(CustomerEventsProperties.class)
@ConditionalOnProperty(prefix = "bank.customer-events.consumer", name = "enabled", havingValue = "true")
public class CustomerMessagingConfiguration {

    @Bean
    TopicExchange customerEventsExchange(CustomerEventsProperties properties) {
        return new TopicExchange(properties.exchange(), true, false);
    }

    @Bean
    TopicExchange customerEventsDeadLetterExchange(CustomerEventsProperties properties) {
        return new TopicExchange(properties.deadLetterExchange(), true, false);
    }

    @Bean
    Queue customerChangedQueue(CustomerEventsProperties properties) {
        return new Queue(
                properties.queue(),
                true,
                false,
                false,
                Map.of(
                        "x-dead-letter-exchange", properties.deadLetterExchange(),
                        "x-dead-letter-routing-key", properties.deadLetterRoutingKey()
                )
        );
    }

    @Bean
    Queue customerChangedDeadLetterQueue(CustomerEventsProperties properties) {
        return new Queue(properties.deadLetterQueue(), true);
    }

    @Bean
    Binding customerChangedBinding(
            Queue customerChangedQueue,
            TopicExchange customerEventsExchange,
            CustomerEventsProperties properties
    ) {
        return BindingBuilder.bind(customerChangedQueue).to(customerEventsExchange).with(properties.routingKey());
    }

    @Bean
    Binding customerChangedDeadLetterBinding(
            Queue customerChangedDeadLetterQueue,
            TopicExchange customerEventsDeadLetterExchange,
            CustomerEventsProperties properties
    ) {
        return BindingBuilder.bind(customerChangedDeadLetterQueue)
                .to(customerEventsDeadLetterExchange)
                .with(properties.deadLetterRoutingKey());
    }
}
