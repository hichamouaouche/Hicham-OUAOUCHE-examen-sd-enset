package ma.enset.exam.beneficiary.domain;

/** Violation d'une règle métier côté Command. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
