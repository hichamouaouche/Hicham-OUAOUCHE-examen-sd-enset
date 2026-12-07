package ma.enset.exam.transfer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record ExecuteTransferCommand(@TargetAggregateIdentifier String id) {
}
