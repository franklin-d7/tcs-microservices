package com.tcs.bank.account.domain.exception;

public final class InvalidReportRangeException extends DomainException {

    public InvalidReportRangeException() {
        super("INVALID_REPORT_RANGE", "The report start date must not be after the end date.");
    }
}
