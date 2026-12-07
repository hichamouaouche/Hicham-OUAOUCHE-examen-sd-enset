package ma.enset.exam.transfer.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * États d'un virement et transitions autorisées par les règles métier :
 * <pre>
 *   PENDING --> EXECUTED
 *   PENDING --> REJECTED
 *   PENDING --> CANCELED
 *   EXECUTED, REJECTED, CANCELED : états finaux
 * </pre>
 */
public enum TransferStatus {
    PENDING, EXECUTED, REJECTED, CANCELED;

    public Set<TransferStatus> allowedTargets() {
        return this == PENDING ? EnumSet.of(EXECUTED, REJECTED, CANCELED) : EnumSet.noneOf(TransferStatus.class);
    }

    public boolean canTransitionTo(TransferStatus target) {
        return allowedTargets().contains(target);
    }
}
