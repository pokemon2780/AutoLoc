package tn.esprit.autoloc.service;

import java.math.BigDecimal;
import tn.esprit.autoloc.dto.ChiffreAffairesAgenceDTO;

import java.util.List;

import tn.esprit.autoloc.dto.AgenceDTO;

public interface IAgenceService {
    AgenceDTO create(AgenceDTO agence);

    AgenceDTO findById(Long id);

    List<AgenceDTO> findAll();

    AgenceDTO update(Long id, AgenceDTO agence);

    void deleteById(Long id);

    List<AgenceDTO> rechercherAgencesParMontantContrat(BigDecimal montant);

    List<ChiffreAffairesAgenceDTO> calculerChiffreAffairesParAgence();
}
