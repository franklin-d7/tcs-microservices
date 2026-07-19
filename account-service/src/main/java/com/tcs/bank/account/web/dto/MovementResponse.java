package com.tcs.bank.account.web.dto;

import com.tcs.bank.account.application.MovementResult;
import com.tcs.bank.account.domain.model.MovementKind;
import com.tcs.bank.account.domain.model.MovementStatus;
import com.tcs.bank.account.domain.model.MovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MovementResponse(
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

    public static MovementResponse from(MovementResult movement) {
        return new MovementResponse(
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
