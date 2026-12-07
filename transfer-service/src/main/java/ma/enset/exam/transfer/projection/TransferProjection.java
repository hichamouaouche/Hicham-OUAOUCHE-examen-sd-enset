package ma.enset.exam.transfer.projection;

import lombok.RequiredArgsConstructor;
import ma.enset.exam.transfer.domain.TransferStatus;
import ma.enset.exam.transfer.event.*;
import ma.enset.exam.transfer.query.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Côté Query : projection des événements en table H2 + gestionnaires de requêtes. */
@Component
@ProcessingGroup("transfer-projection")
@RequiredArgsConstructor
public class TransferProjection {

    private final TransferViewRepository repository;

    @EventHandler
    public void on(TransferCreatedEvent e) {
        TransferView v = new TransferView();
        v.setId(e.id());
        v.setBeneficiaryId(e.beneficiaryId());
        v.setSourceRib(e.sourceRib());
        v.setAmount(e.amount());
        v.setDescription(e.description());
        v.setDate(e.date());
        v.setType(e.type());
        v.setStatus(e.status());
        v.setLastUpdate(e.date());
        repository.save(v);
    }

    @EventHandler
    public void on(TransferExecutedEvent e) {
        repository.findById(e.id()).ifPresent(v -> {
            v.setStatus(TransferStatus.EXECUTED);
            v.setLastUpdate(e.executedAt());
            repository.save(v);
        });
    }

    @EventHandler
    public void on(TransferRejectedEvent e) {
        repository.findById(e.id()).ifPresent(v -> {
            v.setStatus(TransferStatus.REJECTED);
            v.setRejectionReason(e.reason());
            v.setLastUpdate(e.rejectedAt());
            repository.save(v);
        });
    }

    @EventHandler
    public void on(TransferCanceledEvent e) {
        repository.findById(e.id()).ifPresent(v -> {
            v.setStatus(TransferStatus.CANCELED);
            v.setLastUpdate(e.canceledAt());
            repository.save(v);
        });
    }

    // ------------------------------------------------------------ Query handlers

    @QueryHandler
    public List<TransferDto> handle(FindAllTransfersQuery q) {
        return repository.findAllByOrderByDateDesc().stream().map(TransferProjection::toDto).toList();
    }

    @QueryHandler
    public Optional<TransferDto> handle(FindTransferByIdQuery q) {
        return repository.findById(q.id()).map(TransferProjection::toDto);
    }

    @QueryHandler
    public List<TransferDto> handle(FindTransfersByBeneficiaryQuery q) {
        return repository.findByBeneficiaryIdOrderByDateDesc(q.beneficiaryId()).stream().map(TransferProjection::toDto).toList();
    }

    @QueryHandler
    public List<TransferDto> handle(FindTransfersByStatusQuery q) {
        return repository.findByStatusOrderByDateDesc(q.status()).stream().map(TransferProjection::toDto).toList();
    }

    @QueryHandler
    public TransferStatistics handle(GetTransferStatisticsQuery q) {
        List<TransferView> all = repository.findAll();
        Map<String, Long> counts = new LinkedHashMap<>();
        for (TransferStatus s : TransferStatus.values()) {
            counts.put(s.name(), all.stream().filter(t -> t.getStatus() == s).count());
        }
        return new TransferStatistics(all.size(), counts, sum(all, TransferStatus.EXECUTED), sum(all, TransferStatus.PENDING));
    }

    private static BigDecimal sum(List<TransferView> all, TransferStatus status) {
        return all.stream().filter(t -> t.getStatus() == status).map(TransferView::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static TransferDto toDto(TransferView v) {
        return new TransferDto(v.getId(), v.getBeneficiaryId(), v.getSourceRib(), v.getAmount(), v.getDescription(),
                v.getDate(), v.getType(), v.getStatus(), v.getRejectionReason(), v.getLastUpdate());
    }
}
