package ma.enset.bank.command.events;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountCreditedEvent(String id, String operationId, BigDecimal amount, Instant occurredAt) {}
