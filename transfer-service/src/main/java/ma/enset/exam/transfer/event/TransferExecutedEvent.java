package ma.enset.exam.transfer.event;

import java.time.Instant;

public record TransferExecutedEvent(String id, Instant executedAt) {
}
