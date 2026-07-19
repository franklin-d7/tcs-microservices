package com.tcs.bank.account.domain.repository;

import com.tcs.bank.account.domain.model.Movement;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface MovementRepository {

    Movement save(Movement movement);

    Optional<Movement> findById(UUID movementId);

    Optional<UUID> findAccountIdByMovementId(UUID movementId);

    List<Movement> findByAccountId(UUID accountId);

    List<Movement> findByAccountIdsWithin(
            Collection<UUID> accountIds,
            Instant fromInclusive,
            Instant toExclusive
    );

    /**
     * Returns the resulting balance of the latest movement strictly before the supplied boundary for each account.
     */
    Map<UUID, BigDecimal> findResultingBalancesBefore(
            Collection<UUID> accountIds,
            Instant boundaryExclusive
    );
}
