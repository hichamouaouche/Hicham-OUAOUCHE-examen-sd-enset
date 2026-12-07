package ma.enset.exam.beneficiary.mcp;

import lombok.RequiredArgsConstructor;
import ma.enset.exam.beneficiary.query.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP exposés à l'assistant : uniquement la partie LECTURE (Query side) du service.
 */
@Component
@RequiredArgsConstructor
public class BeneficiaryMcpTools {

    private final QueryGateway queryGateway;

    @Tool(name = "list_beneficiaries", description = "Liste tous les bénéficiaires enregistrés (id, nom, prénom, RIB, type de personne).")
    public List<BeneficiaryDto> listBeneficiaries() {
        return queryGateway.query(new FindAllBeneficiariesQuery(), ResponseTypes.multipleInstancesOf(BeneficiaryDto.class)).join();
    }

    @Tool(name = "search_beneficiaries", description = "Recherche des bénéficiaires par texte libre : nom, prénom ou fragment de RIB.")
    public List<BeneficiaryDto> searchBeneficiaries(@ToolParam(description = "Texte à rechercher, par exemple un nom") String text) {
        return queryGateway.query(new SearchBeneficiariesQuery(text), ResponseTypes.multipleInstancesOf(BeneficiaryDto.class)).join();
    }

    @Tool(name = "get_beneficiary_by_id", description = "Retourne un bénéficiaire à partir de son identifiant (UUID).")
    public BeneficiaryDto getBeneficiaryById(@ToolParam(description = "Identifiant UUID du bénéficiaire") String id) {
        return queryGateway.query(new FindBeneficiaryByIdQuery(id), ResponseTypes.optionalInstanceOf(BeneficiaryDto.class))
                .join().orElse(null);
    }

    @Tool(name = "get_beneficiary_by_rib", description = "Retourne un bénéficiaire à partir de son RIB (24 chiffres).")
    public BeneficiaryDto getBeneficiaryByRib(@ToolParam(description = "RIB de 24 chiffres") String rib) {
        return queryGateway.query(new FindBeneficiaryByRibQuery(rib), ResponseTypes.optionalInstanceOf(BeneficiaryDto.class))
                .join().orElse(null);
    }
}
