package tn.esprit.autoloc.service;

import java.math.BigDecimal;
import tn.esprit.autoloc.dto.ChiffreAffairesAgenceDTO;

import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Agence;
import tn.esprit.autoloc.dto.AgenceDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.AgenceMapper;
import tn.esprit.autoloc.repository.IAgenceRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AgenceServiceImpl implements IAgenceService {

    private final IAgenceRepository repository;
    private final AgenceMapper mapper;

    @Override
    public List<AgenceDTO> findAll() {
        return repository.findAll().stream().map(mapper::toDTO).toList();
    }

    @Override
    public AgenceDTO findById(Long id) {
        return mapper.toDTO(findEntityById(id));
    }

    private Agence findEntityById(Long id) {
        Objects.requireNonNull(id, "L'identifiant est obligatoire");
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agence", id));
    }

    @Override
    @Transactional
    public AgenceDTO create(AgenceDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        if (dto.getIdAgence() != null) {
            throw new IllegalArgumentException("Une création ne doit pas avoir d'identifiant");
        }
        validate(dto);
        Agence entity = mapper.toEntity(dto);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public AgenceDTO update(Long id, AgenceDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        Agence entity = findEntityById(id);
        validate(dto);
        mapper.updateEntity(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Agence", id);
        }
        repository.deleteById(id);
    }

    private void validate(AgenceDTO agence) {
        if (agence.getNom() == null || agence.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de l'agence est obligatoire");
        }
    }

    @Override
    public List<AgenceDTO> rechercherAgencesParMontantContrat(BigDecimal montant) {
        if (montant == null || montant.signum() < 0) {
            throw new IllegalArgumentException("Le montant doit être positif ou nul");
        }
        return repository.findDistinctByVehicules_Reservations_Contrat_MontantTotalGreaterThan(montant)
                .stream().map(mapper::toDTO).toList();
    }

    @Override
    public List<ChiffreAffairesAgenceDTO> calculerChiffreAffairesParAgence() {
        return repository.calculerChiffreAffairesParAgence();
    }
}
