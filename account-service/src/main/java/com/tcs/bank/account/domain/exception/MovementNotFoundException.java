package com.tcs.bank.account.domain.exception;

import java.util.UUID;

public final class MovementNotFoundException extends DomainException {

    public MovementNotFoundException(UUID movementId) {
        super("MOVEMENT_NOT_FOUND", "Movement %s was not found.".formatted(movementId));
    }
}
