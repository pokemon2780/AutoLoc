package tn.esprit.autoloc.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.autoloc.domain.StatutReservation;

/** Réponse des opérations d'affectation, sans exposer les entités JPA. */
@Getter
@Setter
public class ReservationResponseDTO {

    private Long idReservation;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private StatutReservation statut;
    private Long idClient;
    private Long idVehicule;
    private Long idContrat;
}
