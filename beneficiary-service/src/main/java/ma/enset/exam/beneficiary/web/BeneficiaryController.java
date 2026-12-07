package ma.enset.exam.beneficiary.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.enset.exam.beneficiary.command.CreateBeneficiaryCommand;
import ma.enset.exam.beneficiary.command.DeleteBeneficiaryCommand;
import ma.enset.exam.beneficiary.command.UpdateBeneficiaryCommand;
import ma.enset.exam.beneficiary.query.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventhandling.DomainEventMessage;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/beneficiaries")
@RequiredArgsConstructor
@Tag(name = "Bénéficiaires", description = "Commandes (écriture) et requêtes (lecture) CQRS")
public class BeneficiaryController {

    private final CommandGateway commandGateway;
    private final QueryGateway queryGateway;
    private final EventStore eventStore;

    // ----------------------------------------------------------------- Commands

    @PostMapping
    @Operation(summary = "Créer un bénéficiaire (vérifie la validité du RIB)")
    public CompletableFuture<ResponseEntity<Map<String, String>>> create(@RequestBody BeneficiaryRequest r) {
        String id = UUID.randomUUID().toString();
        return commandGateway.send(new CreateBeneficiaryCommand(id, r.name(), r.firstName(), r.rib(), r.personType()))
                .thenApply(x -> ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un bénéficiaire")
    public CompletableFuture<Map<String, String>> update(@PathVariable String id, @RequestBody BeneficiaryRequest r) {
        return commandGateway.send(new UpdateBeneficiaryCommand(id, r.name(), r.firstName(), r.rib(), r.personType()))
                .thenApply(x -> Map.of("id", id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un bénéficiaire")
    public CompletableFuture<ResponseEntity<Void>> delete(@PathVariable String id) {
        return commandGateway.send(new DeleteBeneficiaryCommand(id)).thenApply(x -> ResponseEntity.noContent().build());
    }

    // ------------------------------------------------------------------ Queries

    @GetMapping
    @Operation(summary = "Lister les bénéficiaires")
    public CompletableFuture<List<BeneficiaryDto>> all() {
        return queryGateway.query(new FindAllBeneficiariesQuery(), ResponseTypes.multipleInstancesOf(BeneficiaryDto.class));
    }

    @GetMapping("/search")
    @Operation(summary = "Rechercher par nom, prénom ou RIB")
    public CompletableFuture<List<BeneficiaryDto>> search(@RequestParam("q") String q) {
        return queryGateway.query(new SearchBeneficiariesQuery(q), ResponseTypes.multipleInstancesOf(BeneficiaryDto.class));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un bénéficiaire")
    public CompletableFuture<BeneficiaryDto> byId(@PathVariable String id) {
        return queryGateway.query(new FindBeneficiaryByIdQuery(id), ResponseTypes.optionalInstanceOf(BeneficiaryDto.class))
                .thenApply(o -> o.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bénéficiaire introuvable : " + id)));
    }

    /** Relecture du flux d'événements (preuve de l'Event Sourcing). */
    @GetMapping("/{id}/events")
    @Operation(summary = "Historique des événements de l'agrégat (Event Store)")
    public List<Map<String, Object>> events(@PathVariable String id) {
        return eventStore.readEvents(id).asStream().map((DomainEventMessage<?> e) -> Map.<String, Object>of(
                "sequence", e.getSequenceNumber(),
                "type", e.getPayloadType().getSimpleName(),
                "timestamp", e.getTimestamp().toString(),
                "payload", e.getPayload())).toList();
    }
}
