package com.tcs.bank.account.messaging;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("bank.customer-events")
public record CustomerEventsProperties(
        String exchange,
        String routingKey,
        String queue,
        String deadLetterExchange,
        String deadLetterQueue,
        String deadLetterRoutingKey,
        Consumer consumer
) {

    public record Consumer(boolean enabled) {
    }
}
