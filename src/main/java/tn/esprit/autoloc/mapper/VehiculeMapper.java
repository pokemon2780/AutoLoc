package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.dto.VehiculeDTO;

@Component
public class VehiculeMapper {

    public VehiculeDTO toDTO(Vehicule entity) {
        if (entity == null) {
            return null;
        }
        VehiculeDTO dto = new VehiculeDTO();
        dto.setIdVehicule(entity.getIdVehicule());
        dto.setImmatriculation(entity.getImmatriculation());
        dto.setMarque(entity.getMarque());
        dto.setModele(entity.getModele());
        dto.setCategorie(entity.getCategorie());
        dto.setTarifJournalier(entity.getTarifJournalier());
        dto.setStatut(entity.getStatut());
        dto.setIdAgence(entity.getAgence() == null ? null : entity.getAgence().getIdAgence());
        return dto;
    }

    public Vehicule toEntity(VehiculeDTO dto) {
        Vehicule entity = new Vehicule();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(VehiculeDTO dto, Vehicule entity) {
        entity.setImmatriculation(dto.getImmatriculation());
        entity.setMarque(dto.getMarque());
        entity.setModele(dto.getModele());
        entity.setCategorie(dto.getCategorie());
        entity.setTarifJournalier(dto.getTarifJournalier());
        entity.setStatut(dto.getStatut());
    }
}
