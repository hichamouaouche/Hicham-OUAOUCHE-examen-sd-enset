package ma.enset.exam.beneficiary.command;

import ma.enset.exam.beneficiary.domain.PersonType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record UpdateBeneficiaryCommand(
        @TargetAggregateIdentifier String id,
        String name,
        String firstName,
        String rib,
        PersonType personType) {
}
