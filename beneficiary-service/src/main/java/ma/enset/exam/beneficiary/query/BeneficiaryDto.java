package ma.enset.exam.beneficiary.query;

import ma.enset.exam.beneficiary.domain.PersonType;

import java.time.Instant;

/** Représentation « lecture » d'un bénéficiaire. */
public record BeneficiaryDto(String id, String name, String firstName, String rib, PersonType personType, Instant createdAt) {
}
