package ma.enset.bank.command.events;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountCreatedEvent(String id, BigDecimal initialBalance, String currency, Instant occurredAt) {}
