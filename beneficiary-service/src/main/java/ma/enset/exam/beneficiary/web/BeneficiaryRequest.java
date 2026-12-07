package ma.enset.exam.beneficiary.web;

import ma.enset.exam.beneficiary.domain.PersonType;

public record BeneficiaryRequest(String name, String firstName, String rib, PersonType personType) {
}
