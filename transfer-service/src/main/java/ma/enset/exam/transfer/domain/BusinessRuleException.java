package ma.enset.exam.transfer.domain;

import org.axonframework.commandhandling.CommandExecutionException;

/**
 * Violation d'une règle métier. Le {@code code} est transporté comme « details » de la
 * CommandExecutionException afin que l'API puisse choisir le bon statut HTTP.
 */
public class BusinessRuleException extends CommandExecutionException {
    public static final String RULE_VIOLATION = "RULE_VIOLATION";
    public static final String INVALID_TRANSITION = "INVALID_TRANSITION";

    public BusinessRuleException(String message, String code) {
        super(message, null, code);
    }
}
