package com.tcs.bank.account.customerprojection.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface CustomerProjectionJpaRepository extends JpaRepository<CustomerProjectionEntity, UUID> {

    @Modifying
    @Query(value = """
            insert into customer_projection (
                customer_id,
                name,
                identification,
                status,
                aggregate_version,
                updated_at
            ) values (
                :customerId,
                :name,
                :identification,
                :status,
                :aggregateVersion,
                :updatedAt
            )
            on conflict (customer_id) do update
            set name = excluded.name,
                identification = excluded.identification,
                status = excluded.status,
                aggregate_version = excluded.aggregate_version,
                updated_at = excluded.updated_at
            where customer_projection.aggregate_version < excluded.aggregate_version
            """, nativeQuery = true)
    int applyIfNewer(
            @Param("customerId") UUID customerId,
            @Param("name") String name,
            @Param("identification") String identification,
            @Param("status") String status,
            @Param("aggregateVersion") long aggregateVersion,
            @Param("updatedAt") Instant updatedAt
    );
}
