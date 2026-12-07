package ma.enset.exam.transfer.domain;

import ma.enset.exam.transfer.command.CancelTransferCommand;
import ma.enset.exam.transfer.command.CreateTransferCommand;
import ma.enset.exam.transfer.command.ExecuteTransferCommand;
import ma.enset.exam.transfer.command.RejectTransferCommand;
import ma.enset.exam.transfer.event.TransferCanceledEvent;
import ma.enset.exam.transfer.event.TransferCreatedEvent;
import ma.enset.exam.transfer.event.TransferExecutedEvent;
import ma.enset.exam.transfer.event.TransferRejectedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Agrégat « Virement » (côté Command, Event Sourcing).
 * Règles à la création : montant strictement supérieur à 100 DH et solde du compte source suffisant.
 * Règles de cycle de vie : voir {@link TransferStatus}.
 */
@Aggregate
public class TransferAggregate {

    public static final BigDecimal MIN_AMOUNT_EXCLUSIVE = new BigDecimal("100");

    @AggregateIdentifier
    private String id;
    private TransferStatus status;

    protected TransferAggregate() {
        // requis par Axon
    }

    // ---------------------------------------------------------------- Commands

    @CommandHandler
    public TransferAggregate(CreateTransferCommand cmd) {
        if (cmd.beneficiaryId() == null || cmd.beneficiaryId().isBlank()) {
            throw rule("L'identifiant du bénéficiaire est obligatoire.");
        }
        if (cmd.sourceRib() == null || !cmd.sourceRib().matches("\\d{24}")) {
            throw rule("Le RIB du compte débité doit comporter 24 chiffres.");
        }
        if (cmd.amount() == null || cmd.amount().compareTo(MIN_AMOUNT_EXCLUSIVE) <= 0) {
            throw rule("Le montant du virement doit être strictement supérieur à 100 DH.");
        }
        BigDecimal balance = checkAccountBalance(cmd.sourceRib());
        if (balance.compareTo(cmd.amount()) < 0) {
            throw rule("Solde insuffisant : solde du compte " + balance.toPlainString() + " DH < montant "
                    + cmd.amount().toPlainString() + " DH.");
        }
        AggregateLifecycle.apply(new TransferCreatedEvent(
                cmd.id(), cmd.beneficiaryId(), cmd.sourceRib(), cmd.amount().setScale(2, RoundingMode.HALF_UP),
                cmd.description(), cmd.date() != null ? cmd.date() : Instant.now(),
                cmd.type() != null ? cmd.type() : TransferType.NORMAL, TransferStatus.PENDING));
    }

    @CommandHandler
    public void handle(ExecuteTransferCommand cmd) {
        requireTransition(TransferStatus.EXECUTED);
        AggregateLifecycle.apply(new TransferExecutedEvent(id, Instant.now()));
    }

    @CommandHandler
    public void handle(RejectTransferCommand cmd) {
        requireTransition(TransferStatus.REJECTED);
        AggregateLifecycle.apply(new TransferRejectedEvent(id, cmd.reason(), Instant.now()));
    }

    @CommandHandler
    public void handle(CancelTransferCommand cmd) {
        requireTransition(TransferStatus.CANCELED);
        AggregateLifecycle.apply(new TransferCanceledEvent(id, Instant.now()));
    }

    // ---------------------------------------------------------- Event sourcing

    @EventSourcingHandler
    public void on(TransferCreatedEvent e) {
        this.id = e.id();
        this.status = e.status();
    }

    @EventSourcingHandler
    public void on(TransferExecutedEvent e) {
        this.status = TransferStatus.EXECUTED;
    }

    @EventSourcingHandler
    public void on(TransferRejectedEvent e) {
        this.status = TransferStatus.REJECTED;
    }

    @EventSourcingHandler
    public void on(TransferCanceledEvent e) {
        this.status = TransferStatus.CANCELED;
    }

    // ------------------------------------------------------------ Règles métier

    private void requireTransition(TransferStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new BusinessRuleException(
                    "Transition interdite : " + status + " -> " + target
                            + (status.allowedTargets().isEmpty() ? " (état final)" : " (autorisées : " + status.allowedTargets() + ")"),
                    BusinessRuleException.INVALID_TRANSITION);
        }
    }

    private static BusinessRuleException rule(String message) {
        return new BusinessRuleException(message, BusinessRuleException.RULE_VIOLATION);
    }

    /**
     * Simulation de la vérification du solde (service bancaire externe non disponible pour le POC).
     * Solde simulé = 6 chiffres du numéro de compte (positions 17 à 22 du RIB) / 10, en DH.
     * Exemple : ...050000.. -> 5 000,00 DH.
     */
    private BigDecimal checkAccountBalance(String rib) {
        return new BigDecimal(rib.substring(16, 22)).divide(BigDecimal.TEN, 2, RoundingMode.UNNECESSARY);
    }
}
