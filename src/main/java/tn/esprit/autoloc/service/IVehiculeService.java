package tn.esprit.autoloc.service;

import java.time.LocalDate;
import tn.esprit.autoloc.domain.CategorieVehicule;

import java.util.List;

import tn.esprit.autoloc.dto.VehiculeDTO;

public interface IVehiculeService {
    VehiculeDTO create(VehiculeDTO vehicule);

    VehiculeDTO findById(Long id);

    List<VehiculeDTO> findAll();

    VehiculeDTO update(Long id, VehiculeDTO vehicule);

    void deleteById(Long id);

    VehiculeDTO affecterVehiculeAEquipement(Long idVehicule, Long idEquipement);

    VehiculeDTO affecterMaintenanceAvehicule(String description, String immatriculation);

    List<VehiculeDTO> rechercherVehiculesDisponibles(String ville, CategorieVehicule categorie,
                                                     LocalDate dateDebut, LocalDate dateFin);
}
