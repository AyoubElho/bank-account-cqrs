package ma.enset.bank.command.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record CreateAccountRequest(
        @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal initialBalance,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}
