package ma.enset.bank.query.entities;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.*;
import ma.enset.bank.common.AccountStatus;

@Entity
@Table(name = "accounts")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Account {
    @Id private String id;
    // Decimal strings preserve cents when a browser reads amounts beyond Number's exact range.
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal balance;
    @Column(nullable = false, length = 3) private String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private AccountStatus status;
    @Column(nullable = false) private Instant createdAt;
}
