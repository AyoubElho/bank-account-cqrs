package ma.enset.bank.query.handlers;

import ma.enset.bank.common.AccountNotFoundException;
import ma.enset.bank.query.dto.AccountStatement;
import ma.enset.bank.query.entities.*;
import ma.enset.bank.query.queries.*;
import ma.enset.bank.query.repositories.*;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class AccountQueryHandler {
    private final AccountRepository accounts;
    private final AccountOperationRepository operations;

    public AccountQueryHandler(AccountRepository accounts, AccountOperationRepository operations) {
        this.accounts = accounts;
        this.operations = operations;
    }

    @QueryHandler
    public Account[] handle(GetAllAccountsQuery query) {
        // Arrays preserve their element type when Jackson transports the response over gRPC.
        return accounts.findAll(Sort.by("createdAt")).toArray(Account[]::new);
    }

    @QueryHandler
    public AccountStatement handle(GetAccountStatementQuery query) {
        Account account = accounts.findById(query.accountId()).orElseThrow(() -> new AccountNotFoundException(query.accountId()));
        return new AccountStatement(account, operations.findByAccountIdOrderBySequenceNumberAsc(query.accountId()));
    }

}
