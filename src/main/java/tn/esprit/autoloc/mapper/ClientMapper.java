package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.dto.ClientDTO;

@Component
public class ClientMapper {

    public ClientDTO toDTO(Client entity) {
        if (entity == null) {
            return null;
        }
        ClientDTO dto = new ClientDTO();
        dto.setIdClient(entity.getIdClient());
        dto.setNom(entity.getNom());
        dto.setPrenom(entity.getPrenom());
        dto.setEmail(entity.getEmail());
        dto.setTelephone(entity.getTelephone());
        dto.setNumPermis(entity.getNumPermis());
        dto.setDateInscription(entity.getDateInscription());
        return dto;
    }

    public Client toEntity(ClientDTO dto) {
        Client entity = new Client();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(ClientDTO dto, Client entity) {
        entity.setNom(dto.getNom());
        entity.setPrenom(dto.getPrenom());
        entity.setEmail(dto.getEmail());
        entity.setTelephone(dto.getTelephone());
        entity.setNumPermis(dto.getNumPermis());
        entity.setDateInscription(dto.getDateInscription());
    }
}
