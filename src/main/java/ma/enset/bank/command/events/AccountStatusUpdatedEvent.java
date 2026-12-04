package ma.enset.bank.command.events;

import ma.enset.bank.common.AccountStatus;

public record AccountStatusUpdatedEvent(String id, AccountStatus status) {}
