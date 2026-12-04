package ma.enset.bank.query.repositories;

import java.util.List;
import ma.enset.bank.query.entities.AccountOperation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountOperationRepository extends JpaRepository<AccountOperation, String> {
    List<AccountOperation> findByAccountIdOrderBySequenceNumberAsc(String accountId);
}
