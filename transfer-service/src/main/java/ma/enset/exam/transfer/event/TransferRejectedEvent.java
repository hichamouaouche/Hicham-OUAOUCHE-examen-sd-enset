package ma.enset.exam.transfer.event;

import java.time.Instant;

public record TransferRejectedEvent(String id, String reason, Instant rejectedAt) {
}
