package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Agence;
import tn.esprit.autoloc.dto.AgenceDTO;

@Component
public class AgenceMapper {

    public AgenceDTO toDTO(Agence entity) {
        if (entity == null) {
            return null;
        }
        AgenceDTO dto = new AgenceDTO();
        dto.setIdAgence(entity.getIdAgence());
        dto.setNom(entity.getNom());
        dto.setVille(entity.getVille());
        dto.setAdresse(entity.getAdresse());
        dto.setTelephone(entity.getTelephone());
        return dto;
    }

    public Agence toEntity(AgenceDTO dto) {
        Agence entity = new Agence();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(AgenceDTO dto, Agence entity) {
        entity.setNom(dto.getNom());
        entity.setVille(dto.getVille());
        entity.setAdresse(dto.getAdresse());
        entity.setTelephone(dto.getTelephone());
    }
}
