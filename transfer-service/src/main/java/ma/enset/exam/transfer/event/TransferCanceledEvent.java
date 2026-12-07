package ma.enset.exam.transfer.event;

import java.time.Instant;

public record TransferCanceledEvent(String id, Instant canceledAt) {
}
