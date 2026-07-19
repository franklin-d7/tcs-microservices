package com.tcs.bank.customer.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(CustomerEventsProperties.class)
@ConditionalOnProperty(prefix = "bank.customer-events.publisher", name = "enabled", havingValue = "true")
public class CustomerMessagingConfiguration {

    @Bean
    TopicExchange customerEventsExchange(CustomerEventsProperties properties) {
        return new TopicExchange(properties.exchange(), true, false);
    }
}
