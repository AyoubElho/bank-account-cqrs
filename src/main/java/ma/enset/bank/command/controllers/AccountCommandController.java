package ma.enset.bank.command.controllers;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import jakarta.validation.Valid;
import ma.enset.bank.command.commands.*;
import ma.enset.bank.command.dto.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/commands/accounts")
public class AccountCommandController {
    private final CommandGateway gateway;

    public AccountCommandController(CommandGateway gateway) { this.gateway = gateway; }

    @PostMapping
    public ResponseEntity<Map<String, String>> create(@Valid @RequestBody CreateAccountRequest request) {
        String id = UUID.randomUUID().toString();
        gateway.send(new AddAccountCommand(id, request.initialBalance(), request.currency())).orTimeout(10, java.util.concurrent.TimeUnit.SECONDS).join();
        return ResponseEntity.created(URI.create("/queries/accounts/" + id + "/statement")).body(Map.of("id", id));
    }

    @PostMapping("/{id}/credit")
    public ResponseEntity<Void> credit(@PathVariable String id, @Valid @RequestBody AmountRequest request) {
        gateway.send(new CreditAccountCommand(id, request.amount())).orTimeout(10, java.util.concurrent.TimeUnit.SECONDS).join();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/debit")
    public ResponseEntity<Void> debit(@PathVariable String id, @Valid @RequestBody AmountRequest request) {
        gateway.send(new DebitAccountCommand(id, request.amount())).orTimeout(10, java.util.concurrent.TimeUnit.SECONDS).join();
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> status(@PathVariable String id, @Valid @RequestBody StatusRequest request) {
        gateway.send(new UpdateAccountStatusCommand(id, request.status())).orTimeout(10, java.util.concurrent.TimeUnit.SECONDS).join();
        return ResponseEntity.noContent().build();
    }
}
