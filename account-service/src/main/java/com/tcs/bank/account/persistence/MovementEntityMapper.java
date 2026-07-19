package com.tcs.bank.account.persistence;

import com.tcs.bank.account.domain.model.Movement;
import com.tcs.bank.account.persistence.entity.MovementEntity;
import org.springframework.stereotype.Component;

@Component
public class MovementEntityMapper {

    public MovementEntity toEntity(Movement movement) {
        return new MovementEntity(
                movement.id(),
                movement.accountId(),
                movement.occurredAt(),
                movement.type(),
                movement.kind(),
                movement.value(),
                movement.resultingBalance(),
                movement.status(),
                movement.reversalOfMovementId(),
                movement.reversalMovementId()
        );
    }

    public Movement toDomain(MovementEntity entity) {
        return Movement.reconstitute(
                entity.getId(),
                entity.getAccountId(),
                entity.getOccurredAt(),
                entity.getType(),
                entity.getKind(),
                entity.getValue(),
                entity.getResultingBalance(),
                entity.getStatus(),
                entity.getReversalOfMovementId(),
                entity.getReversalMovementId()
        );
    }
}
