package com.tcs.bank.account.messaging.inbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface CustomerEventInboxJpaRepository extends JpaRepository<CustomerEventInboxEntity, UUID> {

    @Modifying
    @Query(value = """
            insert into customer_event_inbox (event_id, processed_at)
            values (:eventId, :processedAt)
            on conflict (event_id) do nothing
            """, nativeQuery = true)
    int registerIfAbsent(@Param("eventId") UUID eventId, @Param("processedAt") Instant processedAt);
}
