package ma.enset.bank.command.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record AmountRequest(
        @NotNull @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 17, fraction = 2) BigDecimal amount) {}
