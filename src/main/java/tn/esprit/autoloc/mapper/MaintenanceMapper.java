package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Maintenance;
import tn.esprit.autoloc.dto.MaintenanceDTO;

@Component
public class MaintenanceMapper {

    public MaintenanceDTO toDTO(Maintenance entity) {
        if (entity == null) {
            return null;
        }
        MaintenanceDTO dto = new MaintenanceDTO();
        dto.setIdMaintenance(entity.getIdMaintenance());
        dto.setDateDebut(entity.getDateDebut());
        dto.setDateFin(entity.getDateFin());
        dto.setDescription(entity.getDescription());
        dto.setIdVehicule(entity.getVehicule() == null ? null : entity.getVehicule().getIdVehicule());
        return dto;
    }

    public Maintenance toEntity(MaintenanceDTO dto) {
        Maintenance entity = new Maintenance();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(MaintenanceDTO dto, Maintenance entity) {
        entity.setDateDebut(dto.getDateDebut());
        entity.setDateFin(dto.getDateFin());
        entity.setDescription(dto.getDescription());
    }
}
