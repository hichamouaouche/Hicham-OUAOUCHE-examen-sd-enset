package ma.enset.exam.transfer.projection;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.enset.exam.transfer.domain.TransferStatus;
import ma.enset.exam.transfer.domain.TransferType;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class TransferView {
    @Id
    private String id;
    private String beneficiaryId;
    private String sourceRib;
    @Column(precision = 19, scale = 2)
    private BigDecimal amount;
    private String description;
    private Instant date;
    @Enumerated(EnumType.STRING)
    private TransferType type;
    @Enumerated(EnumType.STRING)
    private TransferStatus status;
    private String rejectionReason;
    private Instant lastUpdate;
}
