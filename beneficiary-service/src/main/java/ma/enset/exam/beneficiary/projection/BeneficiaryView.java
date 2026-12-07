package ma.enset.exam.beneficiary.projection;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.enset.exam.beneficiary.domain.PersonType;

import java.time.Instant;

/** Modèle de lecture (table H2) alimenté par les événements. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class BeneficiaryView {
    @Id
    private String id;
    private String name;
    private String firstName;
    private String rib;
    @Enumerated(EnumType.STRING)
    private PersonType personType;
    private Instant createdAt;
}
