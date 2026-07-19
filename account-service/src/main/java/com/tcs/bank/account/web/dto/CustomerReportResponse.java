package com.tcs.bank.account.web.dto;

import com.tcs.bank.account.application.CustomerReportResult;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CustomerReportResponse(
        UUID customerId,
        LocalDate from,
        LocalDate to,
        String timeZone,
        List<AccountReportResponse> accounts
) {

    public static CustomerReportResponse from(CustomerReportResult report) {
        return new CustomerReportResponse(
                report.customerId(),
                report.from(),
                report.to(),
                report.timeZone(),
                report.accounts().stream().map(AccountReportResponse::from).toList()
        );
    }
}
