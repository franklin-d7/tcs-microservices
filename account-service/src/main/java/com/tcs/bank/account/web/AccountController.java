package com.tcs.bank.account.web;

import com.tcs.bank.account.application.AccountApplicationService;
import com.tcs.bank.account.web.dto.AccountResponse;
import com.tcs.bank.account.web.dto.CreateAccountRequest;
import com.tcs.bank.account.web.dto.UpdateAccountRequest;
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
@RequestMapping({"/api/v1/accounts", "/cuentas"})
public class AccountController {

    private final AccountApplicationService accountApplicationService;

    public AccountController(AccountApplicationService accountApplicationService) {
        this.accountApplicationService = accountApplicationService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody CreateAccountRequest request) {
        var account = accountApplicationService.create(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{accountId}")
                .buildAndExpand(account.id())
                .toUri();
        return ResponseEntity.created(location).body(AccountResponse.from(account));
    }

    @GetMapping("/{accountId}")
    public AccountResponse getById(@PathVariable UUID accountId) {
        return AccountResponse.from(accountApplicationService.getById(accountId));
    }

    @GetMapping
    public List<AccountResponse> list() {
        return accountApplicationService.list().stream()
                .map(AccountResponse::from)
                .toList();
    }

    @PutMapping("/{accountId}")
    public AccountResponse update(@PathVariable UUID accountId, @Valid @RequestBody UpdateAccountRequest request) {
        return AccountResponse.from(accountApplicationService.update(accountId, request.toCommand()));
    }

    /**
     * Deactivation keeps the account and all of its movements available for financial audit.
     */
    @DeleteMapping("/{accountId}")
    public ResponseEntity<Void> deactivate(@PathVariable UUID accountId) {
        accountApplicationService.deactivate(accountId);
        return ResponseEntity.noContent().build();
    }
}
