package ma.enset.exam.transfer.command;

import ma.enset.exam.transfer.domain.TransferType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateTransferCommand(
        @TargetAggregateIdentifier String id,
        String beneficiaryId,
        String sourceRib,
        BigDecimal amount,
        String description,
        Instant date,
        TransferType type) {
}
