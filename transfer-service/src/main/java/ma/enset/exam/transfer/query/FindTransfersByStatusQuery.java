package ma.enset.exam.transfer.query;

import ma.enset.exam.transfer.domain.TransferStatus;

public record FindTransfersByStatusQuery(TransferStatus status) {
}
