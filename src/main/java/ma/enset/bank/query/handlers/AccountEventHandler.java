package ma.enset.bank.query.handlers;

import java.math.BigDecimal;
import java.time.Instant;
import ma.enset.bank.command.events.*;
import ma.enset.bank.common.*;
import ma.enset.bank.query.entities.*;
import ma.enset.bank.query.queries.GetAccountStatementQuery;
import ma.enset.bank.query.repositories.*;
import org.axonframework.eventhandling.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("accounts")
public class AccountEventHandler {
    private final AccountRepository accounts;
    private final AccountOperationRepository operations;
    private final QueryUpdateEmitter emitter;

    public AccountEventHandler(AccountRepository accounts, AccountOperationRepository operations, QueryUpdateEmitter emitter) {
        this.accounts = accounts;
        this.operations = operations;
        this.emitter = emitter;
    }

    @EventHandler
    public void on(AccountCreatedEvent event) {
        accounts.save(new Account(event.id(), event.initialBalance(), event.currency(), AccountStatus.CREATED, event.occurredAt()));
    }

    @EventHandler
    public void on(AccountActivatedEvent event) { setStatus(event.id(), AccountStatus.ACTIVE); }

    @EventHandler
    public void on(AccountStatusUpdatedEvent event) { setStatus(event.id(), event.status()); }

    @EventHandler
    public void on(AccountCreditedEvent event, DomainEventMessage<?> message) {
        project(event.id(), event.operationId(), "CREDIT", event.amount(), event.occurredAt(), message.getSequenceNumber());
    }

    @EventHandler
    public void on(AccountDebitedEvent event, DomainEventMessage<?> message) {
        project(event.id(), event.operationId(), "DEBIT", event.amount(), event.occurredAt(), message.getSequenceNumber());
    }

    private void setStatus(String id, AccountStatus status) {
        Account account = accounts.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
        account.setStatus(status);
        accounts.save(account);
    }

    private void project(String id, String operationId, String type, BigDecimal amount, Instant at, long sequence) {
        Account account = accounts.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
        account.setBalance("CREDIT".equals(type) ? account.getBalance().add(amount) : account.getBalance().subtract(amount));
        accounts.save(account);
        AccountOperation operation = operations.save(new AccountOperation(operationId, id, type, amount, account.getBalance(), at, sequence));
        // Axon defers emission until the event-processing unit of work commits.
        emitter.emit(GetAccountStatementQuery.class, query -> query.accountId().equals(id), operation);
    }
}
