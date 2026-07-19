package com.tcs.bank.account.web;

import com.tcs.bank.account.application.ReportApplicationService;
import com.tcs.bank.account.domain.exception.InvalidReportRequestException;
import com.tcs.bank.account.web.dto.CustomerReportResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping({"/api/v1/reports", "/reportes"})
public class ReportController {

    private final ReportApplicationService reportApplicationService;

    public ReportController(ReportApplicationService reportApplicationService) {
        this.reportApplicationService = reportApplicationService;
    }

    @GetMapping
    public CustomerReportResponse report(
            @RequestParam(name = "customerId", required = false) UUID customerId,
            @RequestParam(name = "clienteId", required = false) UUID clienteId,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "fechaDesde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "fechaHasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta
    ) {
        return CustomerReportResponse.from(reportApplicationService.report(
                resolveParameter(customerId, clienteId, "customerId", "clienteId"),
                resolveParameter(from, fechaDesde, "from", "fechaDesde"),
                resolveParameter(to, fechaHasta, "to", "fechaHasta")
        ));
    }

    private <T> T resolveParameter(T versionedValue, T spanishValue, String versionedName, String spanishName) {
        if (versionedValue == null && spanishValue == null) {
            throw new InvalidReportRequestException("%s or %s is required.".formatted(versionedName, spanishName));
        }
        if (versionedValue != null && spanishValue != null && !versionedValue.equals(spanishValue)) {
            throw new InvalidReportRequestException(
                    "%s and %s must have the same value when both are supplied."
                            .formatted(versionedName, spanishName)
            );
        }
        return versionedValue != null ? versionedValue : spanishValue;
    }
}
