package ma.enset.exam.beneficiary.projection;

import lombok.RequiredArgsConstructor;
import ma.enset.exam.beneficiary.event.BeneficiaryCreatedEvent;
import ma.enset.exam.beneficiary.event.BeneficiaryDeletedEvent;
import ma.enset.exam.beneficiary.event.BeneficiaryUpdatedEvent;
import ma.enset.exam.beneficiary.query.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Côté Query : met à jour le modèle de lecture à partir des événements et répond aux requêtes.
 */
@Component
@ProcessingGroup("beneficiary-projection")
@RequiredArgsConstructor
public class BeneficiaryProjection {

    private final BeneficiaryViewRepository repository;

    // ------------------------------------------------------------ Event handlers

    @EventHandler
    public void on(BeneficiaryCreatedEvent e, @Timestamp Instant timestamp) {
        BeneficiaryView v = new BeneficiaryView();
        v.setId(e.id());
        v.setName(e.name());
        v.setFirstName(e.firstName());
        v.setRib(e.rib());
        v.setPersonType(e.personType());
        v.setCreatedAt(timestamp);
        repository.save(v);
    }

    @EventHandler
    public void on(BeneficiaryUpdatedEvent e) {
        repository.findById(e.id()).ifPresent(v -> {
            v.setName(e.name());
            v.setFirstName(e.firstName());
            v.setRib(e.rib());
            v.setPersonType(e.personType());
            repository.save(v);
        });
    }

    @EventHandler
    public void on(BeneficiaryDeletedEvent e) {
        repository.deleteById(e.id());
    }

    // ------------------------------------------------------------ Query handlers

    @QueryHandler
    public List<BeneficiaryDto> handle(FindAllBeneficiariesQuery q) {
        return repository.findAll().stream().map(BeneficiaryProjection::toDto).toList();
    }

    @QueryHandler
    public Optional<BeneficiaryDto> handle(FindBeneficiaryByIdQuery q) {
        return repository.findById(q.id()).map(BeneficiaryProjection::toDto);
    }

    @QueryHandler
    public Optional<BeneficiaryDto> handle(FindBeneficiaryByRibQuery q) {
        return repository.findByRib(q.rib()).map(BeneficiaryProjection::toDto);
    }

    @QueryHandler
    public List<BeneficiaryDto> handle(SearchBeneficiariesQuery q) {
        return repository.search(q.text() == null ? "" : q.text()).stream().map(BeneficiaryProjection::toDto).toList();
    }

    private static BeneficiaryDto toDto(BeneficiaryView v) {
        return new BeneficiaryDto(v.getId(), v.getName(), v.getFirstName(), v.getRib(), v.getPersonType(), v.getCreatedAt());
    }
}
