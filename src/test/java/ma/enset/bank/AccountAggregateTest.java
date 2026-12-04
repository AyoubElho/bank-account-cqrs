package ma.enset.bank;

import java.math.BigDecimal;
import java.time.Instant;
import ma.enset.bank.command.aggregates.AccountAggregate;
import ma.enset.bank.command.commands.*;
import ma.enset.bank.command.events.*;
import ma.enset.bank.common.*;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.axonframework.test.matchers.Matchers.*;
import static org.hamcrest.Matchers.*;

class AccountAggregateTest {
    private AggregateTestFixture<AccountAggregate> fixture;
    private final AccountCreatedEvent created = new AccountCreatedEvent("a1", new BigDecimal("100.00"), "MAD", Instant.EPOCH);

    @BeforeEach void setUp() { fixture = new AggregateTestFixture<>(AccountAggregate.class); }

    @Test void createsAndActivates() {
        fixture.givenNoPriorActivity().when(new AddAccountCommand("a1", BigDecimal.ZERO, "MAD"))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(payloadsMatching(exactSequenceOf(instanceOf(AccountCreatedEvent.class), instanceOf(AccountActivatedEvent.class))));
    }

    @Test void rejectsNegativeOpeningBalance() {
        fixture.givenNoPriorActivity().when(new AddAccountCommand("a1", new BigDecimal("-1"), "MAD"))
                .expectException(BusinessException.class).expectNoEvents();
    }

    @Test void rejectsUnknownCurrency() {
        fixture.givenNoPriorActivity().when(new AddAccountCommand("a1", BigDecimal.ZERO, "ABC"))
                .expectException(BusinessException.class).expectNoEvents();
    }

    @ParameterizedTest @ValueSource(strings = {"0", "-1", "0.001", "100000000000000000.00"})
    void rejectsInvalidCreditAmounts(String amount) {
        fixture.given(created, new AccountActivatedEvent("a1"))
                .when(new CreditAccountCommand("a1", new BigDecimal(amount)))
                .expectException(BusinessException.class).expectNoEvents();
    }

    @Test void creditsAnActiveAccount() {
        fixture.given(created, new AccountActivatedEvent("a1"))
                .when(new CreditAccountCommand("a1", new BigDecimal("25.00")))
                .expectSuccessfulHandlerExecution().expectEventsMatching(payloadsMatching(exactSequenceOf(
                        matches((AccountCreditedEvent e) -> e.id().equals("a1") && e.amount().compareTo(new BigDecimal("25")) == 0))));
    }

    @Test void rejectsOverdraft() {
        fixture.given(created, new AccountActivatedEvent("a1"))
                .when(new DebitAccountCommand("a1", new BigDecimal("100.01")))
                .expectException(BusinessException.class).expectNoEvents();
    }

    @Test void allowsWithdrawingTheExactBalance() {
        fixture.given(created, new AccountActivatedEvent("a1"))
                .when(new DebitAccountCommand("a1", new BigDecimal("100")))
                .expectSuccessfulHandlerExecution().expectEventsMatching(payloadsMatching(exactSequenceOf(instanceOf(AccountDebitedEvent.class))));
    }

    @Test void rehydratesBalanceFromCreditAndDebitEvents() {
        fixture.given(created, new AccountActivatedEvent("a1"),
                        new AccountCreditedEvent("a1", "c1", new BigDecimal("20"), Instant.EPOCH),
                        new AccountDebitedEvent("a1", "d1", new BigDecimal("50"), Instant.EPOCH))
                .when(new DebitAccountCommand("a1", new BigDecimal("70.01")))
                .expectException(BusinessException.class).expectNoEvents();
    }

    @Test void rejectsTransactionsOnSuspendedAccount() {
        fixture.given(created, new AccountActivatedEvent("a1"), new AccountStatusUpdatedEvent("a1", AccountStatus.SUSPENDED))
                .when(new CreditAccountCommand("a1", BigDecimal.ONE))
                .expectException(BusinessException.class).expectNoEvents();
    }

    @Test void rejectsTransactionsBeforeActivation() {
        fixture.given(created).when(new DebitAccountCommand("a1", BigDecimal.ONE))
                .expectException(BusinessException.class).expectNoEvents();
    }

    @Test void suspendsAndReactivates() {
        fixture.given(created, new AccountActivatedEvent("a1"), new AccountStatusUpdatedEvent("a1", AccountStatus.SUSPENDED))
                .when(new UpdateAccountStatusCommand("a1", AccountStatus.ACTIVE))
                .expectEvents(new AccountStatusUpdatedEvent("a1", AccountStatus.ACTIVE));
    }

    @Test void rejectsCreatedAsAnUpdateStatus() {
        fixture.given(created, new AccountActivatedEvent("a1"))
                .when(new UpdateAccountStatusCommand("a1", AccountStatus.CREATED))
                .expectException(BusinessException.class).expectNoEvents();
    }

    @Test void rejectsBalanceOverflow() {
        fixture.given(new AccountCreatedEvent("a1", new BigDecimal("99999999999999999.99"), "MAD", Instant.EPOCH), new AccountActivatedEvent("a1"))
                .when(new CreditAccountCommand("a1", new BigDecimal("0.01")))
                .expectException(BusinessException.class).expectNoEvents();
    }
}
