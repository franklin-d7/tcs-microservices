package com.tcs.bank.account.application;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CustomerReportResult(
        UUID customerId,
        LocalDate from,
        LocalDate to,
        String timeZone,
        List<AccountReportResult> accounts
) {
}
