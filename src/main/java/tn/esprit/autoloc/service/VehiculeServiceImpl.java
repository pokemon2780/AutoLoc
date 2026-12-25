package tn.esprit.autoloc.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.dto.VehiculeDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.VehiculeMapper;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.repository.IAgenceRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VehiculeServiceImpl implements IVehiculeService {

    private final IVehiculeRepository repository;
    private final IAgenceRepository agenceRepository;
    private final VehiculeMapper mapper;

    @Override
    public List<VehiculeDTO> findAll() {
        return repository.findAll().stream().map(mapper::toDTO).toList();
    }

    @Override
    public VehiculeDTO findById(Long id) {
        return mapper.toDTO(findEntityById(id));
    }

    private Vehicule findEntityById(Long id) {
        Objects.requireNonNull(id, "L'identifiant est obligatoire");
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicule", id));
    }

    @Override
    @Transactional
    public VehiculeDTO create(VehiculeDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        if (dto.getIdVehicule() != null) {
            throw new IllegalArgumentException("Une création ne doit pas avoir d'identifiant");
        }
        validate(dto);
        Vehicule entity = mapper.toEntity(dto);
        applyAssociations(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public VehiculeDTO update(Long id, VehiculeDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        Vehicule entity = findEntityById(id);
        validate(dto);
        mapper.updateEntity(dto, entity);
        applyAssociations(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Vehicule", id);
        }
        repository.deleteById(id);
    }

    private void applyAssociations(VehiculeDTO dto, Vehicule entity) {
        if (dto.getIdAgence() != null) {
            entity.setAgence(agenceRepository.findById(dto.getIdAgence())
                    .orElseThrow(() -> new ResourceNotFoundException("Agence", dto.getIdAgence())));
        }
    }

    private void validate(VehiculeDTO vehicule) {
        if (vehicule.getTarifJournalier() == null
                || vehicule.getTarifJournalier().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le tarif journalier doit etre positif ou nul");
        }
    }
}
