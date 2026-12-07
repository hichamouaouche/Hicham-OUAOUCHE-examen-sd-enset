package ma.enset.exam.transfer.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.enset.exam.transfer.command.*;
import ma.enset.exam.transfer.domain.TransferStatus;
import ma.enset.exam.transfer.query.*;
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
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@Tag(name = "Virements", description = "Commandes (écriture) et requêtes (lecture) CQRS")
public class TransferController {

    private final CommandGateway commandGateway;
    private final QueryGateway queryGateway;
    private final EventStore eventStore;

    // ----------------------------------------------------------------- Commands

    @PostMapping
    @Operation(summary = "Créer un virement (montant > 100 DH et solde suffisant)")
    public CompletableFuture<ResponseEntity<Map<String, String>>> create(@RequestBody CreateTransferRequest r) {
        String id = UUID.randomUUID().toString();
        return commandGateway.send(new CreateTransferCommand(id, r.beneficiaryId(), r.sourceRib(), r.amount(),
                        r.description(), r.date(), r.type()))
                .thenApply(x -> ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id)));
    }

    @PostMapping("/{id}/execute")
    @Operation(summary = "Exécuter le virement (PENDING -> EXECUTED)")
    public CompletableFuture<Map<String, String>> execute(@PathVariable String id) {
        return commandGateway.send(new ExecuteTransferCommand(id)).thenApply(x -> Map.of("id", id, "status", "EXECUTED"));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Rejeter le virement (PENDING -> REJECTED)")
    public CompletableFuture<Map<String, String>> reject(@PathVariable String id, @RequestBody(required = false) Map<String, String> body) {
        String reason = body == null ? null : body.get("reason");
        return commandGateway.send(new RejectTransferCommand(id, reason)).thenApply(x -> Map.of("id", id, "status", "REJECTED"));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Annuler le virement (PENDING -> CANCELED)")
    public CompletableFuture<Map<String, String>> cancel(@PathVariable String id) {
        return commandGateway.send(new CancelTransferCommand(id)).thenApply(x -> Map.of("id", id, "status", "CANCELED"));
    }

    // ------------------------------------------------------------------ Queries

    @GetMapping
    @Operation(summary = "Lister les virements (filtres optionnels : status, beneficiaryId)")
    public CompletableFuture<List<TransferDto>> all(@RequestParam(required = false) TransferStatus status,
                                                    @RequestParam(required = false) String beneficiaryId) {
        if (beneficiaryId != null && !beneficiaryId.isBlank()) {
            return queryGateway.query(new FindTransfersByBeneficiaryQuery(beneficiaryId), ResponseTypes.multipleInstancesOf(TransferDto.class));
        }
        if (status != null) {
            return queryGateway.query(new FindTransfersByStatusQuery(status), ResponseTypes.multipleInstancesOf(TransferDto.class));
        }
        return queryGateway.query(new FindAllTransfersQuery(), ResponseTypes.multipleInstancesOf(TransferDto.class));
    }

    @GetMapping("/statistics")
    @Operation(summary = "Statistiques globales des virements")
    public CompletableFuture<TransferStatistics> statistics() {
        return queryGateway.query(new GetTransferStatisticsQuery(), ResponseTypes.instanceOf(TransferStatistics.class));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un virement")
    public CompletableFuture<TransferDto> byId(@PathVariable String id) {
        return queryGateway.query(new FindTransferByIdQuery(id), ResponseTypes.optionalInstanceOf(TransferDto.class))
                .thenApply(o -> o.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Virement introuvable : " + id)));
    }

    @GetMapping("/{id}/events")
    @Operation(summary = "Historique des événements du virement (Event Store)")
    public List<Map<String, Object>> events(@PathVariable String id) {
        return eventStore.readEvents(id).asStream().map((DomainEventMessage<?> e) -> Map.<String, Object>of(
                "sequence", e.getSequenceNumber(),
                "type", e.getPayloadType().getSimpleName(),
                "timestamp", e.getTimestamp().toString(),
                "payload", e.getPayload())).toList();
    }
}
