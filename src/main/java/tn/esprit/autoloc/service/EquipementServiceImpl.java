package tn.esprit.autoloc.service;

import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Equipement;
import tn.esprit.autoloc.dto.EquipementDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.EquipementMapper;
import tn.esprit.autoloc.repository.IEquipementRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipementServiceImpl implements IEquipementService {

    private final IEquipementRepository repository;
    private final EquipementMapper mapper;

    @Override
    public List<EquipementDTO> findAll() {
        return repository.findAll().stream().map(mapper::toDTO).toList();
    }

    @Override
    public EquipementDTO findById(Long id) {
        return mapper.toDTO(findEntityById(id));
    }

    private Equipement findEntityById(Long id) {
        Objects.requireNonNull(id, "L'identifiant est obligatoire");
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipement", id));
    }

    @Override
    @Transactional
    public EquipementDTO create(EquipementDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        if (dto.getIdEquipement() != null) {
            throw new IllegalArgumentException("Une création ne doit pas avoir d'identifiant");
        }
        validate(dto);
        Equipement entity = mapper.toEntity(dto);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public EquipementDTO update(Long id, EquipementDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        Equipement entity = findEntityById(id);
        validate(dto);
        mapper.updateEntity(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Equipement", id);
        }
        repository.deleteById(id);
    }

    private void validate(EquipementDTO equipement) {
        if (equipement.getLibelle() == null || equipement.getLibelle().isBlank()) {
            throw new IllegalArgumentException("Le libelle de l'equipement est obligatoire");
        }
    }
}
