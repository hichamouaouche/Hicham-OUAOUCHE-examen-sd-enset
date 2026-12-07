package ma.enset.exam.beneficiary.event;

import ma.enset.exam.beneficiary.domain.PersonType;

public record BeneficiaryCreatedEvent(String id, String name, String firstName, String rib, PersonType personType) {
}
