package com.tcs.bank.account.domain.exception;

public final class OpeningMovementImmutableException extends DomainException {

    public OpeningMovementImmutableException() {
        super("OPENING_MOVEMENT_IMMUTABLE", "An opening movement cannot be reversed or replaced.");
    }
}
