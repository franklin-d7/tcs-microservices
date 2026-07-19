package com.tcs.bank.account.customerprojection.persistence;

import com.tcs.bank.account.customerprojection.CustomerProjection;
import com.tcs.bank.account.customerprojection.CustomerProjectionRepository;
import com.tcs.bank.account.customerprojection.CustomerProjectionStatus;
import com.tcs.bank.customer.events.CustomerChangedEvent;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class CustomerProjectionPersistenceAdapter implements CustomerProjectionRepository {

    private final CustomerProjectionJpaRepository customerProjectionJpaRepository;

    public CustomerProjectionPersistenceAdapter(CustomerProjectionJpaRepository customerProjectionJpaRepository) {
        this.customerProjectionJpaRepository = customerProjectionJpaRepository;
    }

    @Override
    public Optional<CustomerProjection> findByCustomerId(UUID customerId) {
        return customerProjectionJpaRepository.findById(customerId).map(this::toProjection);
    }

    @Override
    public boolean apply(CustomerChangedEvent event) {
        return customerProjectionJpaRepository.applyIfNewer(
                event.customerId(),
                event.name(),
                event.identification(),
                CustomerProjectionStatus.valueOf(event.status()).name(),
                event.aggregateVersion(),
                event.occurredAt()
        ) > 0;
    }

    private CustomerProjection toProjection(CustomerProjectionEntity entity) {
        return new CustomerProjection(
                entity.getCustomerId(),
                entity.getName(),
                entity.getIdentification(),
                entity.getStatus(),
                entity.getAggregateVersion()
        );
    }
}
