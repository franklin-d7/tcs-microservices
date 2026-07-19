package com.tcs.bank.account.persistence;

import com.tcs.bank.account.domain.model.Movement;
import com.tcs.bank.account.domain.repository.MovementRepository;
import com.tcs.bank.account.persistence.repository.MovementJpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class MovementPersistenceAdapter implements MovementRepository {

    private final MovementJpaRepository movementJpaRepository;
    private final MovementEntityMapper movementEntityMapper;

    public MovementPersistenceAdapter(MovementJpaRepository movementJpaRepository, MovementEntityMapper movementEntityMapper) {
        this.movementJpaRepository = movementJpaRepository;
        this.movementEntityMapper = movementEntityMapper;
    }

    @Override
    public Movement save(Movement movement) {
        var entity = movementJpaRepository.saveAndFlush(movementEntityMapper.toEntity(movement));
        return movementEntityMapper.toDomain(entity);
    }

    @Override
    public Optional<Movement> findById(UUID movementId) {
        return movementJpaRepository.findById(movementId).map(movementEntityMapper::toDomain);
    }

    @Override
    public Optional<UUID> findAccountIdByMovementId(UUID movementId) {
        return movementJpaRepository.findAccountIdByMovementId(movementId);
    }

    @Override
    public List<Movement> findByAccountId(UUID accountId) {
        return movementJpaRepository.findByAccountIdOrderByOccurredAtAscIdAsc(accountId).stream()
                .map(movementEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<Movement> findByAccountIdsWithin(
            Collection<UUID> accountIds,
            Instant fromInclusive,
            Instant toExclusive
    ) {
        return movementJpaRepository
                .findByAccountIdsWithin(
                        accountIds,
                        fromInclusive,
                        toExclusive
                )
                .stream()
                .map(movementEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Map<UUID, BigDecimal> findResultingBalancesBefore(
            Collection<UUID> accountIds,
            Instant boundaryExclusive
    ) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }

        return movementJpaRepository.findResultingBalancesBefore(accountIds, boundaryExclusive).stream()
                .collect(Collectors.toMap(
                        snapshot -> snapshot.getAccountId(),
                        snapshot -> snapshot.getResultingBalance()
                ));
    }
}
