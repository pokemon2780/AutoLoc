
package tn.esprit.autoloc.repository;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.autoloc.dto.ChiffreAffairesAgenceDTO;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.domain.Agence;

public interface IAgenceRepository
        extends JpaRepository<Agence, Long> {

    List<Agence> findDistinctByVehicules_Reservations_Contrat_MontantTotalGreaterThan(BigDecimal montant);

    @Query("""
            select new tn.esprit.autoloc.dto.ChiffreAffairesAgenceDTO(
                a.idAgence, a.nom, sum(c.montantTotal))
            from Agence a
            left join a.vehicules v
            left join v.reservations r
            left join r.contrat c
            group by a.idAgence, a.nom
            order by a.idAgence
            """)
    List<ChiffreAffairesAgenceDTO> calculerChiffreAffairesParAgence();
}
