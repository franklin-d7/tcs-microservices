package com.tcs.bank.customer.web;

import com.tcs.bank.customer.application.CreateCustomerCommand;
import com.tcs.bank.customer.application.CustomerApplicationService;
import com.tcs.bank.customer.application.CustomerResult;
import com.tcs.bank.customer.application.UpdateCustomerCommand;
import com.tcs.bank.customer.domain.exception.CustomerNotFoundException;
import com.tcs.bank.customer.domain.exception.InvalidCustomerPasswordException;
import com.tcs.bank.customer.domain.model.CustomerStatus;
import com.tcs.bank.customer.domain.model.Gender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
class CustomerControllerMvcTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("3e991ed4-6ea0-4b0a-8594-0ef994b51420");
    private static final UUID CUSTOMER_IDENTIFIER = UUID.fromString("2f51a2e7-e3e7-479a-8215-8e38f050c5ef");

    @Mock
    private CustomerApplicationService customerApplicationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        var validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerController(customerApplicationService))
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createsACustomerWithoutReturningItsPassword() throws Exception {
        when(customerApplicationService.create(any(CreateCustomerCommand.class))).thenReturn(customer("Ada Lovelace"));

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/customers/" + CUSTOMER_ID)))
                .andExpect(jsonPath("$.id").value(CUSTOMER_ID.toString()))
                .andExpect(jsonPath("$.customerIdentifier").value(CUSTOMER_IDENTIFIER.toString()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void getsAndListsCustomers() throws Exception {
        when(customerApplicationService.getById(CUSTOMER_ID)).thenReturn(customer("Ada Lovelace"));
        when(customerApplicationService.list()).thenReturn(List.of(customer("Ada Lovelace")));

        mockMvc.perform(get("/api/v1/customers/{customerId}", CUSTOMER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ada Lovelace"));

        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(CUSTOMER_ID.toString()));

        mockMvc.perform(get("/clientes/{customerId}", CUSTOMER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ada Lovelace"));
    }

    @Test
    void updatesACustomer() throws Exception {
        when(customerApplicationService.update(eq(CUSTOMER_ID), any(UpdateCustomerCommand.class)))
                .thenReturn(customer("Grace Hopper"));

        mockMvc.perform(put("/api/v1/customers/{customerId}", CUSTOMER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Grace Hopper"));

        verify(customerApplicationService).update(eq(CUSTOMER_ID), any(UpdateCustomerCommand.class));
    }

    @Test
    void logicallyDeletesACustomerWithNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/customers/{customerId}", CUSTOMER_ID))
                .andExpect(status().isNoContent());

        verify(customerApplicationService).deactivate(CUSTOMER_ID);
    }

    @Test
    void returnsAProblemDetailForValidationFailures() throws Exception {
        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ada Lovelace",
                                  "gender": "FEMALE",
                                  "age": -1,
                                  "identification": "ID-123",
                                  "address": "1 Analytical Engine Way",
                                  "phone": "555-0100",
                                  "password": "safe-password"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.violations[0].field").value("age"));

        verifyNoInteractions(customerApplicationService);
    }

    @Test
    void returnsAProblemDetailWhenTheCustomerDoesNotExist() throws Exception {
        when(customerApplicationService.getById(CUSTOMER_ID)).thenThrow(new CustomerNotFoundException(CUSTOMER_ID));

        mockMvc.perform(get("/api/v1/customers/{customerId}", CUSTOMER_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    void returnsADomainProblemDetailForAnOversizedUnicodePassword() throws Exception {
        when(customerApplicationService.create(any(CreateCustomerCommand.class)))
                .thenThrow(new InvalidCustomerPasswordException());

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest("é".repeat(37))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CUSTOMER_PASSWORD"));
    }

    @Test
    void returnsAConflictProblemWhenACustomerUpdateLosesAnOptimisticLockRace() throws Exception {
        when(customerApplicationService.update(eq(CUSTOMER_ID), any(UpdateCustomerCommand.class)))
                .thenThrow(new OptimisticLockingFailureException("simulated optimistic lock conflict"));

        mockMvc.perform(put("/clientes/{customerId}", CUSTOMER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"))
                .andExpect(jsonPath("$.type").value("urn:bank:problem:concurrent-modification"));
    }

    private CustomerResult customer(String name) {
        return new CustomerResult(
                CUSTOMER_ID,
                CUSTOMER_IDENTIFIER,
                name,
                Gender.FEMALE,
                36,
                "ID-123",
                "1 Analytical Engine Way",
                "555-0100",
                CustomerStatus.ACTIVE
        );
    }

    private String createRequest() {
        return createRequest("safe-password");
    }

    private String createRequest(String password) {
        return """
                {
                  "name": "Ada Lovelace",
                  "gender": "FEMALE",
                  "age": 36,
                  "identification": "ID-123",
                  "address": "1 Analytical Engine Way",
                  "phone": "555-0100",
                  "password": "%s"
                }
                """.formatted(password);
    }

    private String updateRequest() {
        return """
                {
                  "name": "Grace Hopper",
                  "gender": "FEMALE",
                  "age": 36,
                  "identification": "ID-123",
                  "address": "1 Analytical Engine Way",
                  "phone": "555-0100"
                }
                """;
    }
}
