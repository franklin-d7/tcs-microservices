package com.tcs.bank.account.persistence.repository;

import com.tcs.bank.account.persistence.entity.MovementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovementJpaRepository extends JpaRepository<MovementEntity, UUID> {

    @Query("select movement.accountId from MovementEntity movement where movement.id = :movementId")
    Optional<UUID> findAccountIdByMovementId(@Param("movementId") UUID movementId);

    List<MovementEntity> findByAccountIdOrderByOccurredAtAscIdAsc(UUID accountId);

    @Query("""
            select movement
            from MovementEntity movement
            where movement.accountId in :accountIds
              and movement.occurredAt >= :fromInclusive
              and movement.occurredAt < :toExclusive
            order by movement.occurredAt asc, movement.id asc
            """)
    List<MovementEntity> findByAccountIdsWithin(
            @Param("accountIds") Collection<UUID> accountIds,
            @Param("fromInclusive") Instant fromInclusive,
            @Param("toExclusive") Instant toExclusive
    );

    /**
     * PostgreSQL DISTINCT ON selects one latest balance snapshot per account in a single bulk query.
     */
    @Query(value = """
            select distinct on (movement.account_id)
                movement.account_id as "accountId",
                movement.resulting_balance as "resultingBalance"
            from movement
            where movement.account_id in (:accountIds)
              and movement.occurred_at < :boundaryExclusive
            order by movement.account_id, movement.occurred_at desc, movement.id desc
            """, nativeQuery = true)
    List<MovementBalanceSnapshot> findResultingBalancesBefore(
            @Param("accountIds") Collection<UUID> accountIds,
            @Param("boundaryExclusive") Instant boundaryExclusive
    );
}
