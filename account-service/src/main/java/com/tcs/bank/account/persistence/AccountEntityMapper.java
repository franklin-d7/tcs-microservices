package com.tcs.bank.account.persistence;

import com.tcs.bank.account.domain.model.Account;
import com.tcs.bank.account.persistence.entity.AccountEntity;
import org.springframework.stereotype.Component;

@Component
public class AccountEntityMapper {

    public AccountEntity toEntity(Account account) {
        return new AccountEntity(
                account.id(),
                account.customerId(),
                account.accountNumber(),
                account.accountType(),
                account.initialBalance(),
                account.currentBalance(),
                account.status(),
                account.version()
        );
    }

    public Account toDomain(AccountEntity entity) {
        return Account.reconstitute(
                entity.getId(),
                entity.getCustomerId(),
                entity.getAccountNumber(),
                entity.getAccountType(),
                entity.getInitialBalance(),
                entity.getCurrentBalance(),
                entity.getStatus(),
                entity.getVersion()
        );
    }
}
