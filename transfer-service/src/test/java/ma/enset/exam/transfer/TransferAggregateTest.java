package ma.enset.exam.transfer;

import ma.enset.exam.transfer.command.CancelTransferCommand;
import ma.enset.exam.transfer.command.CreateTransferCommand;
import ma.enset.exam.transfer.command.ExecuteTransferCommand;
import ma.enset.exam.transfer.command.RejectTransferCommand;
import ma.enset.exam.transfer.domain.BusinessRuleException;
import ma.enset.exam.transfer.domain.TransferAggregate;
import ma.enset.exam.transfer.domain.TransferStatus;
import ma.enset.exam.transfer.domain.TransferType;
import ma.enset.exam.transfer.event.*;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.axonframework.test.matchers.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

class TransferAggregateTest {

    /** Compte dont le solde simulé est 5 000,00 DH (6 chiffres « 050000 » avant la clé). */
    static final String RIB_5000 = "007780000000000005000000";
    static final BigDecimal AMOUNT = new BigDecimal("1500");

    private FixtureConfiguration<TransferAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(TransferAggregate.class);
    }

    private static TransferCreatedEvent created() {
        return new TransferCreatedEvent("t1", "b1", RIB_5000, AMOUNT, "Loyer", Instant.now(), TransferType.NORMAL, TransferStatus.PENDING);
    }

    @Test
    void creationValideProduitTransferCreatedEnPending() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t1", "b1", RIB_5000, AMOUNT, "Loyer", null, TransferType.NORMAL))
                .expectEventsMatching(Matchers.payloadsMatching(Matchers.exactSequenceOf(Matchers.matches(
                        o -> o instanceof TransferCreatedEvent e && e.status() == TransferStatus.PENDING && e.date() != null))));
    }

    @Test
    void montantEgalA100EstRefuse() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t1", "b1", RIB_5000, new BigDecimal("100"), "x", null, TransferType.NORMAL))
                .expectException(BusinessRuleException.class)
                .expectNoEvents();
    }

    @Test
    void montantInferieurA100EstRefuse() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t1", "b1", RIB_5000, new BigDecimal("50"), "x", null, TransferType.NORMAL))
                .expectException(BusinessRuleException.class);
    }

    @Test
    void montantJusteAuDessusDe100EstAccepte() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t1", "b1", RIB_5000, new BigDecimal("100.01"), "x", null, TransferType.NORMAL))
                .expectSuccessfulHandlerExecution();
    }

    @Test
    void soldeInsuffisantEstRefuse() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t1", "b1", RIB_5000, new BigDecimal("5000.01"), "x", null, TransferType.NORMAL))
                .expectException(BusinessRuleException.class)
                .expectNoEvents();
    }

    @Test
    void montantEgalAuSoldeEstAccepte() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t1", "b1", RIB_5000, new BigDecimal("5000"), "x", null, TransferType.INSTANT))
                .expectSuccessfulHandlerExecution();
    }

    // ------------------------------------------------ transitions d'état

    @Test
    void pendingVersExecuted() {
        fixture.given(created()).when(new ExecuteTransferCommand("t1"))
                .expectEventsMatching(Matchers.payloadsMatching(Matchers.exactSequenceOf(Matchers.matches(o -> o instanceof TransferExecutedEvent))));
    }

    @Test
    void pendingVersRejected() {
        fixture.given(created()).when(new RejectTransferCommand("t1", "Conformité"))
                .expectEventsMatching(Matchers.payloadsMatching(Matchers.exactSequenceOf(Matchers.matches(o -> o instanceof TransferRejectedEvent))));
    }

    @Test
    void pendingVersCanceled() {
        fixture.given(created()).when(new CancelTransferCommand("t1"))
                .expectEventsMatching(Matchers.payloadsMatching(Matchers.exactSequenceOf(Matchers.matches(o -> o instanceof TransferCanceledEvent))));
    }

    @Test
    void executedVersCanceledInterdit() {
        fixture.given(created(), new TransferExecutedEvent("t1", Instant.now()))
                .when(new CancelTransferCommand("t1"))
                .expectException(BusinessRuleException.class).expectNoEvents();
    }

    @Test
    void executedVersRejectedInterdit() {
        fixture.given(created(), new TransferExecutedEvent("t1", Instant.now()))
                .when(new RejectTransferCommand("t1", "x")).expectException(BusinessRuleException.class);
    }

    @Test
    void rejectedVersExecutedInterdit() {
        fixture.given(created(), new TransferRejectedEvent("t1", "x", Instant.now()))
                .when(new ExecuteTransferCommand("t1")).expectException(BusinessRuleException.class);
    }

    @Test
    void canceledVersExecutedInterdit() {
        fixture.given(created(), new TransferCanceledEvent("t1", Instant.now()))
                .when(new ExecuteTransferCommand("t1")).expectException(BusinessRuleException.class);
    }

    @Test
    void doubleExecutionInterdite() {
        fixture.given(created(), new TransferExecutedEvent("t1", Instant.now()))
                .when(new ExecuteTransferCommand("t1")).expectException(BusinessRuleException.class);
    }
}
