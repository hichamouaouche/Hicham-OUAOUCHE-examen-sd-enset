package ma.enset.exam.transfer.mcp;

import lombok.RequiredArgsConstructor;
import ma.enset.exam.transfer.domain.TransferStatus;
import ma.enset.exam.transfer.query.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** Outils MCP (lecture seule) du service de virements. */
@Component
@RequiredArgsConstructor
public class TransferMcpTools {

    private final QueryGateway queryGateway;

    @Tool(name = "list_transfers", description = "Liste tous les virements (id, bénéficiaire, RIB débité, montant en DH, type NORMAL/INSTANT, état PENDING/EXECUTED/REJECTED/CANCELED).")
    public List<TransferDto> listTransfers() {
        return queryGateway.query(new FindAllTransfersQuery(), ResponseTypes.multipleInstancesOf(TransferDto.class)).join();
    }

    @Tool(name = "get_transfer_by_id", description = "Retourne un virement à partir de son identifiant UUID.")
    public TransferDto getTransferById(@ToolParam(description = "Identifiant UUID du virement") String id) {
        return queryGateway.query(new FindTransferByIdQuery(id), ResponseTypes.optionalInstanceOf(TransferDto.class)).join().orElse(null);
    }

    @Tool(name = "list_transfers_by_beneficiary", description = "Liste les virements effectués vers un bénéficiaire donné (par son identifiant UUID).")
    public List<TransferDto> listTransfersByBeneficiary(@ToolParam(description = "Identifiant UUID du bénéficiaire") String beneficiaryId) {
        return queryGateway.query(new FindTransfersByBeneficiaryQuery(beneficiaryId), ResponseTypes.multipleInstancesOf(TransferDto.class)).join();
    }

    @Tool(name = "list_transfers_by_status", description = "Liste les virements dans un état donné : PENDING, EXECUTED, REJECTED ou CANCELED.")
    public List<TransferDto> listTransfersByStatus(@ToolParam(description = "PENDING, EXECUTED, REJECTED ou CANCELED") String status) {
        return queryGateway.query(new FindTransfersByStatusQuery(TransferStatus.valueOf(status.trim().toUpperCase())),
                ResponseTypes.multipleInstancesOf(TransferDto.class)).join();
    }

    @Tool(name = "get_transfer_statistics", description = "Statistiques globales : nombre de virements par état, montant total exécuté et montant en attente (en DH).")
    public TransferStatistics getTransferStatistics() {
        return queryGateway.query(new GetTransferStatisticsQuery(), ResponseTypes.instanceOf(TransferStatistics.class)).join();
    }
}
