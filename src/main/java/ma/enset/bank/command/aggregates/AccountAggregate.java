package ma.enset.bank.command.aggregates;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;
import ma.enset.bank.command.commands.*;
import ma.enset.bank.command.events.*;
import ma.enset.bank.common.AccountStatus;
import ma.enset.bank.common.BusinessException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class AccountAggregate {
    @AggregateIdentifier
    private String id;
    private BigDecimal balance;
    private AccountStatus status;

    protected AccountAggregate() {}

    @CommandHandler
    public AccountAggregate(AddAccountCommand command) {
        require(command.id() != null && !command.id().isBlank(), "Account ID is required");
        checkMoney(command.initialBalance(), true);
        try { Currency.getInstance(command.currency()); }
        catch (IllegalArgumentException | NullPointerException e) {
            throw new BusinessException("Currency must be a valid ISO 4217 code");
        }
        apply(new AccountCreatedEvent(command.id(), command.initialBalance(), command.currency(), Instant.now()));
        apply(new AccountActivatedEvent(command.id()));
    }

    @CommandHandler
    public void handle(CreditAccountCommand command) {
        requireActive();
        checkMoney(command.amount(), false);
        checkMoney(balance.add(command.amount()), true);
        apply(new AccountCreditedEvent(id, UUID.randomUUID().toString(), command.amount(), Instant.now()));
    }

    @CommandHandler
    public void handle(DebitAccountCommand command) {
        requireActive();
        checkMoney(command.amount(), false);
        require(balance.compareTo(command.amount()) >= 0, "Insufficient balance");
        apply(new AccountDebitedEvent(id, UUID.randomUUID().toString(), command.amount(), Instant.now()));
    }

    @CommandHandler
    public void handle(UpdateAccountStatusCommand command) {
        require(command.status() == AccountStatus.ACTIVE || command.status() == AccountStatus.SUSPENDED,
                "Status must be ACTIVE or SUSPENDED");
        require(status != command.status(), "Account already has this status");
        apply(new AccountStatusUpdatedEvent(id, command.status()));
    }

    private void requireActive() {
        require(status == AccountStatus.ACTIVE, "Account must be active");
    }

    private void checkMoney(BigDecimal value, boolean allowZero) {
        require(value != null, "Amount is required");
        require(allowZero ? value.signum() >= 0 : value.signum() > 0,
                allowZero ? "Balance must not be negative" : "Amount must be positive");
        require(value.stripTrailingZeros().scale() <= 2, "At most two decimal places are allowed");
        require(value.compareTo(new BigDecimal("99999999999999999.99")) <= 0, "Amount is too large");
    }

    private void require(boolean condition, String message) {
        if (!condition) throw new BusinessException(message);
    }

    @EventSourcingHandler
    public void on(AccountCreatedEvent event) {
        id = event.id();
        balance = event.initialBalance();
        status = AccountStatus.CREATED;
    }

    @EventSourcingHandler
    public void on(AccountActivatedEvent event) { status = AccountStatus.ACTIVE; }

    @EventSourcingHandler
    public void on(AccountCreditedEvent event) { balance = balance.add(event.amount()); }

    @EventSourcingHandler
    public void on(AccountDebitedEvent event) { balance = balance.subtract(event.amount()); }

    @EventSourcingHandler
    public void on(AccountStatusUpdatedEvent event) { status = event.status(); }
}
