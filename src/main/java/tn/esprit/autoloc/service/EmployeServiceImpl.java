package tn.esprit.autoloc.service;

import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Employe;
import tn.esprit.autoloc.dto.EmployeDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.EmployeMapper;
import tn.esprit.autoloc.repository.IEmployeRepository;
import tn.esprit.autoloc.repository.IAgenceRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeServiceImpl implements IEmployeService {

    private final IEmployeRepository repository;
    private final IAgenceRepository agenceRepository;
    private final EmployeMapper mapper;

    @Override
    public List<EmployeDTO> findAll() {
        return repository.findAll().stream().map(mapper::toDTO).toList();
    }

    @Override
    public EmployeDTO findById(Long id) {
        return mapper.toDTO(findEntityById(id));
    }

    private Employe findEntityById(Long id) {
        Objects.requireNonNull(id, "L'identifiant est obligatoire");
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employe", id));
    }

    @Override
    @Transactional
    public EmployeDTO create(EmployeDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        if (dto.getIdEmploye() != null) {
            throw new IllegalArgumentException("Une création ne doit pas avoir d'identifiant");
        }
        validate(dto);
        Employe entity = mapper.toEntity(dto);
        applyAssociations(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public EmployeDTO update(Long id, EmployeDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        Employe entity = findEntityById(id);
        validate(dto);
        mapper.updateEntity(dto, entity);
        applyAssociations(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Employe", id);
        }
        repository.deleteById(id);
    }

    private void applyAssociations(EmployeDTO dto, Employe entity) {
        if (dto.getIdAgence() != null) {
            entity.setAgence(agenceRepository.findById(dto.getIdAgence())
                    .orElseThrow(() -> new ResourceNotFoundException("Agence", dto.getIdAgence())));
        }
    }

    private void validate(EmployeDTO employe) {
        if (employe.getNom() == null || employe.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de l'employe est obligatoire");
        }
        if (employe.getRole() == null) {
            throw new IllegalArgumentException("Le role de l'employe est obligatoire");
        }
    }
}
