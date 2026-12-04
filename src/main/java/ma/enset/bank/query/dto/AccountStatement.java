package ma.enset.bank.query.dto;

import java.util.List;
import ma.enset.bank.query.entities.Account;
import ma.enset.bank.query.entities.AccountOperation;

public record AccountStatement(Account account, List<AccountOperation> operations) {}
