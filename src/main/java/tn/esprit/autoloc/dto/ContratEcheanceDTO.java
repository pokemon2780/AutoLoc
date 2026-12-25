package tn.esprit.autoloc.dto;

import java.time.LocalDate;

/** Contrat identifié comme arrivant prochainement à échéance. */
public record ContratEcheanceDTO(Long idContrat, Long idReservation, LocalDate dateEcheance) {
}
