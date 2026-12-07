package ma.enset.exam.transfer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record RejectTransferCommand(@TargetAggregateIdentifier String id, String reason) {
}
