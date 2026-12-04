package ma.enset.bank.query.entities;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "account_operations", indexes = @Index(name = "idx_operation_account", columnList = "accountId"))
@Getter @NoArgsConstructor @AllArgsConstructor
public class AccountOperation {
    @Id private String id;
    @Column(nullable = false) private String accountId;
    @Column(nullable = false) private String type;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal balanceAfter;
    @Column(nullable = false) private Instant occurredAt;
    @Column(nullable = false) private long sequenceNumber;
}
