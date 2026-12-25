package tn.esprit.autoloc.service;

import java.util.List;
import java.time.LocalDate;

import tn.esprit.autoloc.dto.ContratDTO;
import tn.esprit.autoloc.dto.PaiementDTO;

public interface IContratService {
    ContratDTO create(ContratDTO contrat);

    ContratDTO findById(Long id);

    List<ContratDTO> findAll();

    ContratDTO update(Long id, ContratDTO contrat);

    void deleteById(Long id);

    ContratDTO addPaiement(Long contratId, PaiementDTO paiement);

    ContratDTO removePaiement(Long contratId, Long paiementId);

    ContratDTO affecterContratAReservation(LocalDate dateSignature, LocalDate dateDebut, LocalDate dateFin);
}
