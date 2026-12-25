package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Employe;
import tn.esprit.autoloc.dto.EmployeDTO;

@Component
public class EmployeMapper {

    public EmployeDTO toDTO(Employe entity) {
        if (entity == null) {
            return null;
        }
        EmployeDTO dto = new EmployeDTO();
        dto.setIdEmploye(entity.getIdEmploye());
        dto.setNom(entity.getNom());
        dto.setPrenom(entity.getPrenom());
        dto.setRole(entity.getRole());
        dto.setIdAgence(entity.getAgence() == null ? null : entity.getAgence().getIdAgence());
        return dto;
    }

    public Employe toEntity(EmployeDTO dto) {
        Employe entity = new Employe();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(EmployeDTO dto, Employe entity) {
        entity.setNom(dto.getNom());
        entity.setPrenom(dto.getPrenom());
        entity.setRole(dto.getRole());
    }
}
