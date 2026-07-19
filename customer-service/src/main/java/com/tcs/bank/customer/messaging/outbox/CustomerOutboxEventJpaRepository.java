package com.tcs.bank.customer.messaging.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CustomerOutboxEventJpaRepository extends JpaRepository<CustomerOutboxEventEntity, UUID> {

    @Query(value = """
            select *
            from customer_outbox_event
            where published_at is null
            order by occurred_at, event_id
            limit :batchSize
            for update skip locked
            """, nativeQuery = true)
    List<CustomerOutboxEventEntity> lockNextUnpublished(@Param("batchSize") int batchSize);
}
