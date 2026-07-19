package com.tcs.bank.customer.web;

import com.tcs.bank.customer.application.CustomerApplicationService;
import com.tcs.bank.customer.web.dto.CreateCustomerRequest;
import com.tcs.bank.customer.web.dto.CustomerResponse;
import com.tcs.bank.customer.web.dto.UpdateCustomerRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/api/v1/customers", "/clientes"})
public class CustomerController {

    private final CustomerApplicationService customerApplicationService;

    public CustomerController(CustomerApplicationService customerApplicationService) {
        this.customerApplicationService = customerApplicationService;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        var customer = customerApplicationService.create(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{customerId}")
                .buildAndExpand(customer.id())
                .toUri();
        return ResponseEntity.created(location).body(CustomerResponse.from(customer));
    }

    @GetMapping("/{customerId}")
    public CustomerResponse getById(@PathVariable UUID customerId) {
        return CustomerResponse.from(customerApplicationService.getById(customerId));
    }

    @GetMapping
    public List<CustomerResponse> list() {
        return customerApplicationService.list().stream()
                .map(CustomerResponse::from)
                .toList();
    }

    @PutMapping("/{customerId}")
    public CustomerResponse update(
            @PathVariable UUID customerId,
            @Valid @RequestBody UpdateCustomerRequest request
    ) {
        return CustomerResponse.from(customerApplicationService.update(customerId, request.toCommand()));
    }

    /**
     * DELETE is an idempotent state transition: it retains the customer record and sets its status to INACTIVE.
     */
    @DeleteMapping("/{customerId}")
    public ResponseEntity<Void> deactivate(@PathVariable UUID customerId) {
        customerApplicationService.deactivate(customerId);
        return ResponseEntity.noContent().build();
    }
}
