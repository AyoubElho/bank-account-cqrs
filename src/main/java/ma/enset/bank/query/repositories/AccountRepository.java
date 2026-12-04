package ma.enset.bank.query.repositories;

import ma.enset.bank.query.entities.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, String> {}
