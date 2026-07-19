package com.tcs.bank.account.web;

import com.tcs.bank.account.application.AccountApplicationService;
import com.tcs.bank.account.application.AccountResult;
import com.tcs.bank.account.application.CreateAccountCommand;
import com.tcs.bank.account.application.UpdateAccountCommand;
import com.tcs.bank.account.domain.exception.CustomerProjectionNotReadyException;
import com.tcs.bank.account.domain.model.AccountStatus;
import com.tcs.bank.account.domain.model.AccountType;
import jakarta.persistence.OptimisticLockException;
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
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AccountControllerMvcTest {

    private static final UUID ACCOUNT_ID = UUID.fromString("3e991ed4-6ea0-4b0a-8594-0ef994b51420");
    private static final UUID CUSTOMER_ID = UUID.fromString("2f51a2e7-e3e7-479a-8215-8e38f050c5ef");

    @Mock
    private AccountApplicationService accountApplicationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        var validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new AccountController(accountApplicationService))
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createsAnAccountAndReturnsItsOpeningBalance() throws Exception {
        when(accountApplicationService.create(any(CreateAccountCommand.class))).thenReturn(account());

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountRequest()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/accounts/" + ACCOUNT_ID)))
                .andExpect(jsonPath("$.id").value(ACCOUNT_ID.toString()))
                .andExpect(jsonPath("$.initialBalance").value(100))
                .andExpect(jsonPath("$.currentBalance").value(100))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void getsListsUpdatesAndLogicallyDeletesAccounts() throws Exception {
        when(accountApplicationService.getById(ACCOUNT_ID)).thenReturn(account());
        when(accountApplicationService.list()).thenReturn(List.of(account()));
        when(accountApplicationService.update(
                eq(ACCOUNT_ID),
                argThat(command -> command.accountNumber().equals("ACC-200")
                        && command.accountType() == AccountType.CHECKING)
        )).thenReturn(account());

        mockMvc.perform(get("/cuentas/{accountId}", ACCOUNT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("ACC-100"));

        mockMvc.perform(get("/cuentas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value(CUSTOMER_ID.toString()));

        mockMvc.perform(put("/api/v1/accounts/{accountId}", ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateAccountRequest()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/accounts/{accountId}", ACCOUNT_ID))
                .andExpect(status().isNoContent());

        verify(accountApplicationService).update(
                eq(ACCOUNT_ID),
                argThat(command -> command.accountNumber().equals("ACC-200")
                        && command.accountType() == AccountType.CHECKING)
        );
        verify(accountApplicationService).deactivate(ACCOUNT_ID);
    }

    @Test
    void returnsProblemDetailForInvalidAccountRequests() throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "%s",
                                  "accountNumber": "ACC-100",
                                  "accountType": "SAVINGS",
                                  "initialBalance": -1
                                }
                                """.formatted(CUSTOMER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.violations[0].field").value("initialBalance"));

        verifyNoInteractions(accountApplicationService);
    }

    @Test
    void returnsARetryableProblemWhenTheCustomerProjectionHasNotArrived() throws Exception {
        when(accountApplicationService.create(any(CreateAccountCommand.class)))
                .thenThrow(new CustomerProjectionNotReadyException(CUSTOMER_ID));

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountRequest()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "1"))
                .andExpect(jsonPath("$.code").value("CUSTOMER_PROJECTION_NOT_READY"));
    }

    @Test
    void returnsAConflictProblemWhenAnAccountUpdateLosesAnOptimisticLockRace() throws Exception {
        when(accountApplicationService.update(eq(ACCOUNT_ID), any(UpdateAccountCommand.class)))
                .thenThrow(new OptimisticLockException("simulated optimistic lock conflict"));

        mockMvc.perform(put("/cuentas/{accountId}", ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateAccountRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"))
                .andExpect(jsonPath("$.type").value("urn:bank:problem:concurrent-modification"));
    }

    private AccountResult account() {
        return new AccountResult(
                ACCOUNT_ID,
                CUSTOMER_ID,
                "ACC-100",
                AccountType.SAVINGS,
                new BigDecimal("100.00"),
                new BigDecimal("100.00"),
                AccountStatus.ACTIVE,
                0L
        );
    }

    private String accountRequest() {
        return """
                {
                  "customerId": "%s",
                  "accountNumber": "ACC-100",
                  "accountType": "SAVINGS",
                  "initialBalance": 100.00
                }
                """.formatted(CUSTOMER_ID);
    }

    private String updateAccountRequest() {
        return """
                {
                  "accountNumber": "ACC-200",
                  "accountType": "CHECKING"
                }
                """;
    }
}
