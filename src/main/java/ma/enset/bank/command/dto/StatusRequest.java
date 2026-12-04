package ma.enset.bank.command.dto;

import jakarta.validation.constraints.NotNull;
import ma.enset.bank.common.AccountStatus;

public record StatusRequest(@NotNull AccountStatus status) {}
