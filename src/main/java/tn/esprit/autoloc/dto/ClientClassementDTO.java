package tn.esprit.autoloc.dto;

/** Projection statistique : pas de données personnelles inutiles. */
public record ClientClassementDTO(Long idClient, String nom, String prenom, Long nombreReservations) {
}
