package tn.esprit.autoloc.service;

import java.time.LocalDate;

import java.util.List;

import tn.esprit.autoloc.dto.ReservationDTO;
import tn.esprit.autoloc.dto.ReservationResponseDTO;
import tn.esprit.autoloc.dto.ReservationWithContratRequestDTO;

public interface IReservationService {
    ReservationDTO create(ReservationDTO reservation);

    ReservationDTO findById(Long id);

    List<ReservationDTO> findAll();

    ReservationDTO update(Long id, ReservationDTO reservation);

    void deleteById(Long id);

    ReservationResponseDTO affecterReservationAClient(Long idReservation, String nom, String prenom);

    ReservationResponseDTO creerReservationEtContratAssocie(ReservationWithContratRequestDTO requestDTO);

    List<ReservationDTO> rechercherReservations(Long idClient, Long idVehicule,
                                               LocalDate dateDebut, LocalDate dateFin);
}
