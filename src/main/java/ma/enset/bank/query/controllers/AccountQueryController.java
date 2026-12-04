package ma.enset.bank.query.controllers;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import ma.enset.bank.query.dto.AccountStatement;
import ma.enset.bank.query.entities.*;
import ma.enset.bank.query.queries.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/queries/accounts")
public class AccountQueryController {
    private final QueryGateway gateway;

    public AccountQueryController(QueryGateway gateway) { this.gateway = gateway; }

    @GetMapping
    public CompletableFuture<Account[]> all() {
        return gateway.query(new GetAllAccountsQuery(), Account[].class).orTimeout(10, TimeUnit.SECONDS);
    }

    @GetMapping("/{id}/statement")
    public CompletableFuture<AccountStatement> statement(@PathVariable String id) {
        return gateway.query(new GetAccountStatementQuery(id), AccountStatement.class).orTimeout(10, TimeUnit.SECONDS);
    }

    @GetMapping(value = "/{id}/watch", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<AccountOperation> watch(@PathVariable String id) {
        // Register updates before reading history so an operation cannot fall into the gap.
        return Flux.using(() -> gateway.subscriptionQuery(new GetAccountStatementQuery(id),
                        ResponseTypes.instanceOf(AccountStatement.class), ResponseTypes.instanceOf(AccountOperation.class)),
                result -> result.initialResult().flatMapMany(statement -> Flux.fromIterable(statement.operations()))
                        .concatWith(result.updates()).distinct(AccountOperation::getId),
                result -> result.close());
    }
}
