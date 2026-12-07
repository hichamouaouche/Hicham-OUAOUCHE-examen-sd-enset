package ma.enset.exam.beneficiary;

import ma.enset.exam.beneficiary.command.CreateBeneficiaryCommand;
import ma.enset.exam.beneficiary.command.DeleteBeneficiaryCommand;
import ma.enset.exam.beneficiary.command.UpdateBeneficiaryCommand;
import ma.enset.exam.beneficiary.domain.BeneficiaryAggregate;
import ma.enset.exam.beneficiary.domain.BusinessRuleException;
import ma.enset.exam.beneficiary.domain.PersonType;
import ma.enset.exam.beneficiary.event.BeneficiaryCreatedEvent;
import ma.enset.exam.beneficiary.event.BeneficiaryDeletedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;

class BeneficiaryAggregateTest {

    /** Construit un RIB marocain valide : 22 chiffres + clé = 97 - ((22 chiffres x 100) mod 97). */
    static String validRib(String first22) {
        int key = 97 - new BigInteger(first22).multiply(BigInteger.valueOf(100)).mod(BigInteger.valueOf(97)).intValue();
        return first22 + String.format("%02d", key);
    }

    static final String RIB = validRib("0077800000000000012345");

    private FixtureConfiguration<BeneficiaryAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(BeneficiaryAggregate.class);
    }

    @Test
    void creationAvecRibValideProduitUnEvenement() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", "Alaoui", "Karim", RIB, PersonType.PHYSICAL))
                .expectEvents(new BeneficiaryCreatedEvent("b1", "Alaoui", "Karim", RIB, PersonType.PHYSICAL));
    }

    @Test
    void creationAvecRibInvalideEstRefusee() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", "Alaoui", "Karim", "007780000000000001234500", PersonType.PHYSICAL))
                .expectException(BusinessRuleException.class)
                .expectNoEvents();
    }

    @Test
    void ribDeMauvaiseLongueurEstRefuse() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", "Alaoui", "Karim", "12345", PersonType.PHYSICAL))
                .expectException(BusinessRuleException.class);
    }

    @Test
    void personnePhysiqueSansPrenomEstRefusee() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", "Alaoui", null, RIB, PersonType.PHYSICAL))
                .expectException(BusinessRuleException.class);
    }

    @Test
    void personneMoraleSansPrenomEstAcceptee() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b2", "Maroc Telecom SA", null, RIB, PersonType.MORAL))
                .expectEvents(new BeneficiaryCreatedEvent("b2", "Maroc Telecom SA", null, RIB, PersonType.MORAL));
    }

    @Test
    void modificationApresSuppressionEstRefusee() {
        fixture.given(new BeneficiaryCreatedEvent("b1", "Alaoui", "Karim", RIB, PersonType.PHYSICAL),
                        new BeneficiaryDeletedEvent("b1"))
                .when(new UpdateBeneficiaryCommand("b1", "Autre", "Nom", RIB, PersonType.PHYSICAL))
                .expectException(BusinessRuleException.class);
    }

    @Test
    void suppressionProduitUnEvenement() {
        fixture.given(new BeneficiaryCreatedEvent("b1", "Alaoui", "Karim", RIB, PersonType.PHYSICAL))
                .when(new DeleteBeneficiaryCommand("b1"))
                .expectEvents(new BeneficiaryDeletedEvent("b1"));
    }
}
