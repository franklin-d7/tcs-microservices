package com.tcs.bank.account.web;

import com.tcs.bank.account.application.AccountReportResult;
import com.tcs.bank.account.application.CustomerReportResult;
import com.tcs.bank.account.application.ReportApplicationService;
import com.tcs.bank.account.domain.model.AccountStatus;
import com.tcs.bank.account.domain.model.AccountType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReportControllerMvcTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("3e991ed4-6ea0-4b0a-8594-0ef994b51420");
    private static final UUID ACCOUNT_ID = UUID.fromString("2f51a2e7-e3e7-479a-8215-8e38f050c5ef");

    @Mock
    private ReportApplicationService reportApplicationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ReportController(reportApplicationService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void returnsAccountsAndRangeMovementsForTheRequestedCustomer() throws Exception {
        when(reportApplicationService.report(
                CUSTOMER_ID,
                LocalDate.parse("2026-07-01"),
                LocalDate.parse("2026-07-31")
        )).thenReturn(new CustomerReportResult(
                CUSTOMER_ID,
                LocalDate.parse("2026-07-01"),
                LocalDate.parse("2026-07-31"),
                "UTC",
                List.of(new AccountReportResult(
                        ACCOUNT_ID,
                        "ACC-100",
                        AccountType.SAVINGS,
                        AccountStatus.ACTIVE,
                        new BigDecimal("75.00"),
                        new BigDecimal("100.00"),
                        new BigDecimal("100.00"),
                        List.of()
                ))
        ));

        mockMvc.perform(get("/api/v1/reports")
                        .param("customerId", CUSTOMER_ID.toString())
                        .param("from", "2026-07-01")
                        .param("to", "2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeZone").value("UTC"))
                .andExpect(jsonPath("$.accounts[0].accountId").value(ACCOUNT_ID.toString()))
                .andExpect(jsonPath("$.accounts[0].openingBalance").value(75))
                .andExpect(jsonPath("$.accounts[0].closingBalance").value(100))
                .andExpect(jsonPath("$.accounts[0].balance").value(100));
    }

    @Test
    void acceptsTheSpanishReportAliasAndParameterNames() throws Exception {
        when(reportApplicationService.report(
                CUSTOMER_ID,
                LocalDate.parse("2026-07-01"),
                LocalDate.parse("2026-07-31")
        )).thenReturn(report());

        mockMvc.perform(get("/reportes")
                        .param("clienteId", CUSTOMER_ID.toString())
                        .param("fechaDesde", "2026-07-01")
                        .param("fechaHasta", "2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID.toString()))
                .andExpect(jsonPath("$.accounts[0].closingBalance").value(100));

        verify(reportApplicationService).report(
                CUSTOMER_ID,
                LocalDate.parse("2026-07-01"),
                LocalDate.parse("2026-07-31")
        );
    }

    @Test
    void rejectsConflictingVersionedAndSpanishReportParameters() throws Exception {
        mockMvc.perform(get("/reportes")
                        .param("customerId", CUSTOMER_ID.toString())
                        .param("clienteId", UUID.randomUUID().toString())
                        .param("from", "2026-07-01")
                        .param("to", "2026-07-31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_PARAMETER"));
    }

    private CustomerReportResult report() {
        return new CustomerReportResult(
                CUSTOMER_ID,
                LocalDate.parse("2026-07-01"),
                LocalDate.parse("2026-07-31"),
                "UTC",
                List.of(new AccountReportResult(
                        ACCOUNT_ID,
                        "ACC-100",
                        AccountType.SAVINGS,
                        AccountStatus.ACTIVE,
                        new BigDecimal("75.00"),
                        new BigDecimal("100.00"),
                        new BigDecimal("100.00"),
                        List.of()
                ))
        );
    }
}
