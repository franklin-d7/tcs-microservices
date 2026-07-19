package com.tcs.bank.customer.messaging;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("bank.customer-events")
public record CustomerEventsProperties(
        String exchange,
        String routingKey,
        Publisher publisher
) {

    public record Publisher(
            boolean enabled,
            int batchSize,
            Duration fixedDelay,
            Duration confirmTimeout
    ) {
    }
}
