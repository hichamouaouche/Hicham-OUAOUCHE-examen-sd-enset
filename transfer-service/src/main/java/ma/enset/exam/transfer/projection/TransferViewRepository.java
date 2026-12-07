package ma.enset.exam.transfer.projection;

import ma.enset.exam.transfer.domain.TransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferViewRepository extends JpaRepository<TransferView, String> {
    List<TransferView> findByBeneficiaryIdOrderByDateDesc(String beneficiaryId);

    List<TransferView> findByStatusOrderByDateDesc(TransferStatus status);

    List<TransferView> findAllByOrderByDateDesc();
}
