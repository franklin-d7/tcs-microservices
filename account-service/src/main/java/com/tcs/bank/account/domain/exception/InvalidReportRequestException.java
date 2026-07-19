package com.tcs.bank.account.domain.exception;

public final class InvalidReportRequestException extends DomainException {

    public InvalidReportRequestException(String detail) {
        super("INVALID_REQUEST_PARAMETER", detail);
    }
}
