package ma.enset.exam.beneficiary.domain;

import ma.enset.exam.beneficiary.command.CreateBeneficiaryCommand;
import ma.enset.exam.beneficiary.command.DeleteBeneficiaryCommand;
import ma.enset.exam.beneficiary.command.UpdateBeneficiaryCommand;
import ma.enset.exam.beneficiary.event.BeneficiaryCreatedEvent;
import ma.enset.exam.beneficiary.event.BeneficiaryDeletedEvent;
import ma.enset.exam.beneficiary.event.BeneficiaryUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigInteger;

/**
 * Agrégat « Bénéficiaire » (côté Command) : son état est reconstruit uniquement à partir des événements
 * stockés dans Axon Server (Event Sourcing).
 */
@Aggregate
public class BeneficiaryAggregate {

    @AggregateIdentifier
    private String id;
    private boolean deleted;

    protected BeneficiaryAggregate() {
        // requis par Axon pour la reconstruction depuis les événements
    }

    // ---------------------------------------------------------------- Commands

    @CommandHandler
    public BeneficiaryAggregate(CreateBeneficiaryCommand cmd) {
        checkRules(cmd.name(), cmd.firstName(), cmd.rib(), cmd.personType());
        AggregateLifecycle.apply(new BeneficiaryCreatedEvent(
                cmd.id(), cmd.name().trim(), clean(cmd.firstName()), cmd.rib(), cmd.personType()));
    }

    @CommandHandler
    public void handle(UpdateBeneficiaryCommand cmd) {
        ensureActive();
        checkRules(cmd.name(), cmd.firstName(), cmd.rib(), cmd.personType());
        AggregateLifecycle.apply(new BeneficiaryUpdatedEvent(
                id, cmd.name().trim(), clean(cmd.firstName()), cmd.rib(), cmd.personType()));
    }

    @CommandHandler
    public void handle(DeleteBeneficiaryCommand cmd) {
        ensureActive();
        AggregateLifecycle.apply(new BeneficiaryDeletedEvent(id));
    }

    // ---------------------------------------------------------- Event sourcing

    @EventSourcingHandler
    public void on(BeneficiaryCreatedEvent event) {
        this.id = event.id();
        this.deleted = false;
    }

    @EventSourcingHandler
    public void on(BeneficiaryDeletedEvent event) {
        this.deleted = true;
    }

    // ------------------------------------------------------------ Règles métier

    private void ensureActive() {
        if (deleted) {
            throw new BusinessRuleException("Le bénéficiaire " + id + " a été supprimé : aucune modification possible.");
        }
    }

    private void checkRules(String name, String firstName, String rib, PersonType personType) {
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Le nom (ou la raison sociale) du bénéficiaire est obligatoire.");
        }
        if (personType == null) {
            throw new BusinessRuleException("Le type de personne (PHYSICAL ou MORAL) est obligatoire.");
        }
        if (personType == PersonType.PHYSICAL && (firstName == null || firstName.isBlank())) {
            throw new BusinessRuleException("Le prénom est obligatoire pour une personne physique.");
        }
        if (!callRibValidationService(rib)) {
            throw new BusinessRuleException("RIB invalide : « " + rib + " » (24 chiffres avec clé de contrôle modulo 97 attendus).");
        }
    }

    /**
     * Simulation de l'appel au service REST externe de validation du RIB (permis par l'énoncé pour le POC).
     * RIB marocain : 24 chiffres = banque(3) + ville(3) + compte(16) + clé(2).
     * Clé = 97 - ((22 premiers chiffres x 100) mod 97).
     */
    private boolean callRibValidationService(String rib) {
        if (rib == null || !rib.matches("\\d{24}")) {
            return false;
        }
        BigInteger base = new BigInteger(rib.substring(0, 22)).multiply(BigInteger.valueOf(100));
        int expectedKey = 97 - base.mod(BigInteger.valueOf(97)).intValue();
        return expectedKey == Integer.parseInt(rib.substring(22));
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
