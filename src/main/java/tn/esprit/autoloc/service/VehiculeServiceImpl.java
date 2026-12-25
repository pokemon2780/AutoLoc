package tn.esprit.autoloc.service;

import java.time.LocalDate;
import tn.esprit.autoloc.domain.CategorieVehicule;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.domain.Equipement;
import tn.esprit.autoloc.domain.Maintenance;
import tn.esprit.autoloc.dto.VehiculeDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.VehiculeMapper;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.repository.IAgenceRepository;
import tn.esprit.autoloc.repository.IEquipementRepository;
import tn.esprit.autoloc.repository.IMaintenanceRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VehiculeServiceImpl implements IVehiculeService {

    private final IVehiculeRepository repository;
    private final IAgenceRepository agenceRepository;
    private final VehiculeMapper mapper;
    private final IEquipementRepository equipementRepository;
    private final IMaintenanceRepository maintenanceRepository;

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

    @Override
    @Transactional
    public VehiculeDTO affecterVehiculeAEquipement(Long idVehicule, Long idEquipement) {
        AssociationLookup.requireId(idVehicule, "idVehicule");
        AssociationLookup.requireId(idEquipement, "idEquipement");
        Vehicule vehicule = findEntityById(idVehicule);
        Equipement equipement = equipementRepository.findById(idEquipement)
                .orElseThrow(() -> new ResourceNotFoundException("Equipement", idEquipement));

        // Vehicule est propriétaire de la table de jointure ; pas de doublon.
        if (!vehicule.getEquipements().contains(equipement)) {
            vehicule.getEquipements().add(equipement);
        }
        if (!equipement.getVehicules().contains(vehicule)) {
            equipement.getVehicules().add(vehicule);
        }
        return mapper.toDTO(repository.saveAndFlush(vehicule));
    }

    @Override
    @Transactional
    public VehiculeDTO affecterMaintenanceAvehicule(String description, String immatriculation) {
        String descriptionRecherche = AssociationLookup.requireText(description, "La description", 255);
        String immatriculationRecherche = AssociationLookup.requireText(immatriculation, "L'immatriculation", 20);
        Maintenance maintenance = AssociationLookup.unique(
                maintenanceRepository.findAllByDescriptionIgnoreCase(descriptionRecherche),
                "la maintenance " + descriptionRecherche);
        Vehicule vehicule = AssociationLookup.unique(
                repository.findAllByImmatriculationIgnoreCase(immatriculationRecherche),
                "le véhicule " + immatriculationRecherche);

        Vehicule ancien = maintenance.getVehicule();
        if (ancien != null && ancien != vehicule) {
            ancien.getMaintenances().remove(maintenance);
        }
        // Maintenance est propriétaire de la relation ManyToOne.
        maintenance.setVehicule(vehicule);
        if (!vehicule.getMaintenances().contains(maintenance)) {
            vehicule.getMaintenances().add(maintenance);
        }
        maintenanceRepository.saveAndFlush(maintenance);
        return mapper.toDTO(vehicule);
    }

    @Override
    public List<VehiculeDTO> rechercherVehiculesDisponibles(String ville, CategorieVehicule categorie,
                                                            LocalDate dateDebut, LocalDate dateFin) {
        String villeRecherche = AssociationLookup.requireText(ville, "La ville", 255);
        if (categorie == null) {
            throw new IllegalArgumentException("La catégorie est obligatoire");
        }
        AssociationLookup.requirePeriod(dateDebut, dateFin);
        return repository.rechercherVehiculesDisponibles(villeRecherche, categorie, dateDebut, dateFin,
                        StatutVehicule.DISPONIBLE,
                        List.of(StatutReservation.CONFIRMEE, StatutReservation.EN_ATTENTE))
                .stream().map(mapper::toDTO).toList();
    }
}
