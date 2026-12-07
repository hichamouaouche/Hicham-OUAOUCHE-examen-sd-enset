package ma.enset.exam.transfer.query;

import ma.enset.exam.transfer.domain.TransferStatus;
import ma.enset.exam.transfer.domain.TransferType;

import java.math.BigDecimal;
import java.time.Instant;

public record TransferDto(String id, String beneficiaryId, String sourceRib, BigDecimal amount, String description,
                          Instant date, TransferType type, TransferStatus status, String rejectionReason,
                          Instant lastUpdate) {
}
