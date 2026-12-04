package ma.enset.bank.command.commands;

import ma.enset.bank.common.AccountStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record UpdateAccountStatusCommand(@TargetAggregateIdentifier String id, AccountStatus status) {}
