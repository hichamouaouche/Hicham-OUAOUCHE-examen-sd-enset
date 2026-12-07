package ma.enset.exam.transfer.web;

import ma.enset.exam.transfer.domain.TransferType;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateTransferRequest(String beneficiaryId, String sourceRib, BigDecimal amount, String description,
                                    Instant date, TransferType type) {
}
