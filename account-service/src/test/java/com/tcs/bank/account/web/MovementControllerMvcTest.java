package com.tcs.bank.account.web;

import com.tcs.bank.account.application.CreateMovementCommand;
import com.tcs.bank.account.application.MovementApplicationService;
import com.tcs.bank.account.application.MovementResult;
import com.tcs.bank.account.application.UpdateMovementCommand;
import com.tcs.bank.account.domain.exception.InsufficientFundsException;
import com.tcs.bank.account.domain.model.MovementKind;
import com.tcs.bank.account.domain.model.MovementStatus;
import com.tcs.bank.account.domain.model.MovementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MovementControllerMvcTest {

    private static final UUID ACCOUNT_ID = UUID.fromString("3e991ed4-6ea0-4b0a-8594-0ef994b51420");
    private static final UUID MOVEMENT_ID = UUID.fromString("2f51a2e7-e3e7-479a-8215-8e38f050c5ef");

    @Mock
    private MovementApplicationService movementApplicationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        var validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new MovementController(movementApplicationService))
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createsAndListsMovementsWithTheTypeDerivedByTheApplication() throws Exception {
        when(movementApplicationService.create(any(CreateMovementCommand.class))).thenReturn(debit());
        when(movementApplicationService.listByAccountId(ACCOUNT_ID)).thenReturn(List.of(debit()));

        mockMvc.perform(post("/api/v1/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(movementRequest("-25.00")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/movements/" + MOVEMENT_ID)))
                .andExpect(jsonPath("$.type").value("DEBIT"))
                .andExpect(jsonPath("$.value").value(-25));

        mockMvc.perform(get("/movimientos").param("accountId", ACCOUNT_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].resultingBalance").value(75));
    }

    @Test
    void replacesAndDeletesMovementsThroughAuditPreservingCommands() throws Exception {
        when(movementApplicationService.replace(eq(MOVEMENT_ID), any(UpdateMovementCommand.class))).thenReturn(debit());

        mockMvc.perform(put("/api/v1/movements/{movementId}", MOVEMENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": -20.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(MOVEMENT_ID.toString()));

        mockMvc.perform(delete("/api/v1/movements/{movementId}", MOVEMENT_ID))
                .andExpect(status().isNoContent());

        verify(movementApplicationService).replace(eq(MOVEMENT_ID), any(UpdateMovementCommand.class));
        verify(movementApplicationService).reverse(MOVEMENT_ID);
    }

    @Test
    void returnsTheRequiredInsufficientFundsDetail() throws Exception {
        when(movementApplicationService.create(any(CreateMovementCommand.class))).thenThrow(new InsufficientFundsException());

        mockMvc.perform(post("/api/v1/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(movementRequest("-125.00")))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"))
                .andExpect(jsonPath("$.detail").value("Saldo no disponible"));
    }

    private MovementResult debit() {
        return new MovementResult(
                MOVEMENT_ID,
                ACCOUNT_ID,
                Instant.parse("2026-07-18T10:15:30Z"),
                MovementType.DEBIT,
                MovementKind.TRANSACTION,
                new BigDecimal("-25.00"),
                new BigDecimal("75.00"),
                MovementStatus.BOOKED,
                null,
                null
        );
    }

    private String movementRequest(String value) {
        return """
                {
                  "accountId": "%s",
                  "value": %s
                }
                """.formatted(ACCOUNT_ID, value);
    }
}
