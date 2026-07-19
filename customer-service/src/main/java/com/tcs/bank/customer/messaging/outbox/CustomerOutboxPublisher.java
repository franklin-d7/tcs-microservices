package com.tcs.bank.customer.messaging.outbox;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "bank.customer-events.publisher", name = "enabled", havingValue = "true")
public class CustomerOutboxPublisher {

    private final CustomerOutboxPublicationService publicationService;

    public CustomerOutboxPublisher(CustomerOutboxPublicationService publicationService) {
        this.publicationService = publicationService;
    }

    @Scheduled(fixedDelayString = "${bank.customer-events.publisher.fixed-delay}")
    public void publishPendingEvents() {
        publicationService.publishPendingEvents();
    }
}
