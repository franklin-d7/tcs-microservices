package com.tcs.bank.account.application;

import com.tcs.bank.account.domain.model.Movement;
import com.tcs.bank.account.domain.model.MovementKind;
import com.tcs.bank.account.domain.model.MovementStatus;
import com.tcs.bank.account.domain.model.MovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MovementResult(
        UUID id,
        UUID accountId,
        Instant occurredAt,
        MovementType type,
        MovementKind kind,
        BigDecimal value,
        BigDecimal resultingBalance,
        MovementStatus status,
        UUID reversalOfMovementId,
        UUID reversalMovementId
) {

    public static MovementResult from(Movement movement) {
        return new MovementResult(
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
}
