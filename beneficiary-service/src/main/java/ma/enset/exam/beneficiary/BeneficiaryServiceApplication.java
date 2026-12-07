package ma.enset.exam.beneficiary;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Micro-service de gestion des bénéficiaires (CQRS + Event Sourcing avec Axon Framework). */
@SpringBootApplication
public class BeneficiaryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(BeneficiaryServiceApplication.class, args);
    }
}
