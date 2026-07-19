package com.tcs.bank.account.application;

import com.tcs.bank.account.customerprojection.CustomerProjection;
import com.tcs.bank.account.customerprojection.CustomerProjectionRepository;
import com.tcs.bank.account.customerprojection.CustomerProjectionStatus;
import com.tcs.bank.account.domain.exception.CustomerInactiveException;
import com.tcs.bank.account.domain.exception.CustomerProjectionNotReadyException;
import com.tcs.bank.account.domain.model.AccountType;
import com.tcs.bank.account.domain.repository.AccountRepository;
import com.tcs.bank.account.domain.repository.MovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountApplicationServiceCustomerProjectionTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("2f51a2e7-e3e7-479a-8215-8e38f050c5ef");

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private MovementRepository movementRepository;

    @Mock
    private CustomerProjectionRepository customerProjectionRepository;

    private AccountApplicationService accountApplicationService;

    @BeforeEach
    void setUp() {
        accountApplicationService = new AccountApplicationService(
                accountRepository,
                movementRepository,
                customerProjectionRepository
        );
    }

    @Test
    void rejectsAccountCreationUntilTheCustomerProjectionExists() {
        when(customerProjectionRepository.findByCustomerId(CUSTOMER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountApplicationService.create(command()))
                .isInstanceOf(CustomerProjectionNotReadyException.class)
                .hasMessageContaining("Retry the request shortly");

        verifyNoInteractions(accountRepository, movementRepository);
    }

    @Test
    void rejectsAccountCreationForAnInactiveCustomerProjection() {
        when(customerProjectionRepository.findByCustomerId(CUSTOMER_ID)).thenReturn(Optional.of(
                new CustomerProjection(CUSTOMER_ID, "Ada Lovelace", "ID-123", CustomerProjectionStatus.INACTIVE, 4L)
        ));

        assertThatThrownBy(() -> accountApplicationService.create(command()))
                .isInstanceOf(CustomerInactiveException.class);

        verifyNoInteractions(accountRepository, movementRepository);
    }

    @Test
    void createsAnAccountAndBooksItsOpeningBalanceForAnActiveCustomerProjection() {
        when(customerProjectionRepository.findByCustomerId(CUSTOMER_ID)).thenReturn(Optional.of(
                new CustomerProjection(CUSTOMER_ID, "Ada Lovelace", "ID-123", CustomerProjectionStatus.ACTIVE, 4L)
        ));
        when(accountRepository.accountNumberExists("ACC-100")).thenReturn(false);
        when(accountRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = accountApplicationService.create(new CreateAccountCommand(
                CUSTOMER_ID,
                " ACC-100 ",
                AccountType.SAVINGS,
                new BigDecimal("25.00")
        ));

        assertThat(result.customerId()).isEqualTo(CUSTOMER_ID);
        assertThat(result.accountNumber()).isEqualTo("ACC-100");
        assertThat(result.currentBalance()).isEqualByComparingTo("25.00");
        verify(movementRepository).save(any());
        verify(accountRepository, times(2)).save(any());
    }

    private CreateAccountCommand command() {
        return new CreateAccountCommand(CUSTOMER_ID, "ACC-100", AccountType.SAVINGS, BigDecimal.ZERO);
    }
}
