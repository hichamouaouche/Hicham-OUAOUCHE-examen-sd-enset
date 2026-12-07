package ma.enset.exam.transfer.saga;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.exam.transfer.command.ExecuteTransferCommand;
import ma.enset.exam.transfer.domain.TransferType;
import ma.enset.exam.transfer.event.TransferCreatedEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Réaction événementielle : un virement INSTANTANÉ est exécuté dès sa création
 * (TransferCreatedEvent -> ExecuteTransferCommand). Processeur « subscribing » : uniquement les événements en direct.
 */
@Component
@ProcessingGroup("instant-transfer")
@RequiredArgsConstructor
@Slf4j
public class InstantTransferProcessor {

    private final CommandGateway commandGateway;

    @EventHandler
    public void on(TransferCreatedEvent e) {
        if (e.type() == TransferType.INSTANT) {
            log.info("Virement instantané {} : exécution automatique", e.id());
            commandGateway.send(new ExecuteTransferCommand(e.id()))
                    .exceptionally(ex -> {
                        log.error("Echec de l'exécution automatique de {} : {}", e.id(), ex.getMessage());
                        return null;
                    });
        }
    }
}
