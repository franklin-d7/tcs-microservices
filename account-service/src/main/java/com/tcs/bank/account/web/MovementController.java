package com.tcs.bank.account.web;

import com.tcs.bank.account.application.MovementApplicationService;
import com.tcs.bank.account.web.dto.CreateMovementRequest;
import com.tcs.bank.account.web.dto.MovementResponse;
import com.tcs.bank.account.web.dto.UpdateMovementRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/api/v1/movements", "/movimientos"})
public class MovementController {

    private final MovementApplicationService movementApplicationService;

    public MovementController(MovementApplicationService movementApplicationService) {
        this.movementApplicationService = movementApplicationService;
    }

    @PostMapping
    public ResponseEntity<MovementResponse> create(@Valid @RequestBody CreateMovementRequest request) {
        var movement = movementApplicationService.create(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{movementId}")
                .buildAndExpand(movement.id())
                .toUri();
        return ResponseEntity.created(location).body(MovementResponse.from(movement));
    }

    @GetMapping("/{movementId}")
    public MovementResponse getById(@PathVariable UUID movementId) {
        return MovementResponse.from(movementApplicationService.getById(movementId));
    }

    @GetMapping
    public List<MovementResponse> listByAccountId(@RequestParam UUID accountId) {
        return movementApplicationService.listByAccountId(accountId).stream()
                .map(MovementResponse::from)
                .toList();
    }

    /**
     * Replaces a financial movement by compensating the original and then booking a new movement.
     */
    @PutMapping("/{movementId}")
    public MovementResponse replace(
            @PathVariable UUID movementId,
            @Valid @RequestBody UpdateMovementRequest request
    ) {
        return MovementResponse.from(movementApplicationService.replace(movementId, request.toCommand()));
    }

    /**
     * DELETE is an audit-preserving reversal, not a physical deletion.
     */
    @DeleteMapping("/{movementId}")
    public ResponseEntity<Void> reverse(@PathVariable UUID movementId) {
        movementApplicationService.reverse(movementId);
        return ResponseEntity.noContent().build();
    }
}
