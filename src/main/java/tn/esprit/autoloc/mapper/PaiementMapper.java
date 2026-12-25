package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Paiement;
import tn.esprit.autoloc.dto.PaiementDTO;

@Component
public class PaiementMapper {

    public PaiementDTO toDTO(Paiement entity) {
        if (entity == null) {
            return null;
        }
        PaiementDTO dto = new PaiementDTO();
        dto.setIdPaiement(entity.getIdPaiement());
        dto.setMontant(entity.getMontant());
        dto.setDatePaiement(entity.getDatePaiement());
        dto.setModePaiement(entity.getModePaiement());
        dto.setIdContrat(entity.getContrat() == null ? null : entity.getContrat().getIdContrat());
        return dto;
    }

    public Paiement toEntity(PaiementDTO dto) {
        Paiement entity = new Paiement();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(PaiementDTO dto, Paiement entity) {
        entity.setMontant(dto.getMontant());
        entity.setDatePaiement(dto.getDatePaiement());
        entity.setModePaiement(dto.getModePaiement());
    }
}
