
package tn.esprit.autoloc.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;

public interface IReservationRepository
        extends JpaRepository<Reservation, Long> {

    List<Reservation> findAllByDateDebutAndDateFin(LocalDate dateDebut, LocalDate dateFin);

    @EntityGraph(attributePaths = "vehicule")
    List<Reservation> findAllByStatutAndDateFinLessThanEqual(StatutReservation statut, LocalDate dateFin);

    boolean existsByVehicule_IdVehiculeAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThan(
            Long idVehicule, StatutReservation statut, LocalDate dateDebut, LocalDate dateFin);

    List<Reservation> findAllByClient_IdClientAndVehicule_IdVehiculeAndDateFinBetweenOrderByDateFinDescIdReservationDesc(
            Long idClient, Long idVehicule, LocalDate dateDebut, LocalDate dateFin);
}
