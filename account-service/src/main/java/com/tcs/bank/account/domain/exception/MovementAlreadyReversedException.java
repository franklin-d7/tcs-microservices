package com.tcs.bank.account.domain.exception;

import java.util.UUID;

public final class MovementAlreadyReversedException extends DomainException {

    public MovementAlreadyReversedException(UUID movementId) {
        super("MOVEMENT_ALREADY_REVERSED", "Movement %s has already been reversed.".formatted(movementId));
    }
}
