
package tn.esprit.autoloc.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.dto.ContratEcheanceDTO;

public interface IContratRepository
        extends JpaRepository<Contrat, Long> {

    List<Contrat> findAllByDateSignature(LocalDate dateSignature);

    @Query("""
            select new tn.esprit.autoloc.dto.ContratEcheanceDTO(c.idContrat, r.idReservation, r.dateFin)
            from Contrat c join c.reservation r
            where c.valide = true
              and r.statut = :statut
              and r.dateFin between :dateDebut and :dateFin
            order by r.dateFin, c.idContrat
            """)
    List<ContratEcheanceDTO> findContratsArrivantAEcheance(
            @Param("statut") StatutReservation statut,
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateFin") LocalDate dateFin);

    // Requête dérivée (keyword) : Contrat -> Reservation -> Client.
    List<Contrat> findAllByReservation_Client_NomIgnoreCaseAndReservation_Client_PrenomIgnoreCaseOrderByIdContratAsc(
            String nom, String prenom);
}
