package ma.enset.exam.transfer.query;

import java.math.BigDecimal;
import java.util.Map;

public record TransferStatistics(long totalTransfers, Map<String, Long> countByStatus, BigDecimal totalExecutedAmount,
                                 BigDecimal totalPendingAmount) {
}
