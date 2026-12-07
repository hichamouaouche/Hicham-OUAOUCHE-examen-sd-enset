package ma.enset.exam.beneficiary;

import ma.enset.exam.beneficiary.domain.PersonType;
import ma.enset.exam.beneficiary.projection.BeneficiaryView;
import ma.enset.exam.beneficiary.projection.BeneficiaryViewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest(properties = {"spring.cloud.config.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
class BeneficiarySearchTest {

    @Autowired
    private BeneficiaryViewRepository repository;

    @BeforeEach
    void setUp() {
        save("1", "Alaoui", "Karim", PersonType.PHYSICAL);
        save("2", "Maroc Telecom SA", null, PersonType.MORAL);
    }

    private void save(String id, String name, String firstName, PersonType type) {
        BeneficiaryView v = new BeneficiaryView();
        v.setId(id);
        v.setName(name);
        v.setFirstName(firstName);
        v.setRib("007780000000000001234582");
        v.setPersonType(type);
        repository.save(v);
    }

    @Test
    void rechercheParNomComplet() {
        assertEquals(1, repository.search("Karim Alaoui").size());
        assertEquals(1, repository.search("alaoui karim").size());
    }

    @Test
    void rechercheParPartieDuNomOuRaisonSociale() {
        assertEquals(1, repository.search("alao").size());
        assertEquals(1, repository.search("telecom").size());
    }
}
