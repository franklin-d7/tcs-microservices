package com.tcs.bank.customer.persistence.repository;

import com.tcs.bank.customer.persistence.entity.CustomerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, UUID> {

    boolean existsByIdentification(String identification);

    boolean existsByIdentificationAndIdNot(String identification, UUID id);
}
