package ma.enset.exam.transfer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CancelTransferCommand(@TargetAggregateIdentifier String id) {
}
