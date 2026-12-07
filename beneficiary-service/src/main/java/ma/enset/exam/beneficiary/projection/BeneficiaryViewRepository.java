package ma.enset.exam.beneficiary.projection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryViewRepository extends JpaRepository<BeneficiaryView, String> {

    Optional<BeneficiaryView> findByRib(String rib);

    /** Recherche par nom, prénom, nom complet (dans les deux ordres) ou fragment de RIB. */
    @Query("""
            select b from BeneficiaryView b
            where lower(concat(coalesce(b.firstName, ''), ' ', b.name)) like lower(concat('%', :text, '%'))
               or lower(concat(b.name, ' ', coalesce(b.firstName, ''))) like lower(concat('%', :text, '%'))
               or b.rib like concat('%', :text, '%')
            order by b.name
            """)
    List<BeneficiaryView> search(@Param("text") String text);
}
