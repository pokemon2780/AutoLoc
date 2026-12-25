package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Equipement;
import tn.esprit.autoloc.dto.EquipementDTO;

@Component
public class EquipementMapper {

    public EquipementDTO toDTO(Equipement entity) {
        if (entity == null) {
            return null;
        }
        EquipementDTO dto = new EquipementDTO();
        dto.setIdEquipement(entity.getIdEquipement());
        dto.setLibelle(entity.getLibelle());
        return dto;
    }

    public Equipement toEntity(EquipementDTO dto) {
        Equipement entity = new Equipement();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(EquipementDTO dto, Equipement entity) {
        entity.setLibelle(dto.getLibelle());
    }
}
