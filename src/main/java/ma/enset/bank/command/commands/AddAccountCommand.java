package ma.enset.bank.command.commands;

import java.math.BigDecimal;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record AddAccountCommand(@TargetAggregateIdentifier String id, BigDecimal initialBalance, String currency) {}
