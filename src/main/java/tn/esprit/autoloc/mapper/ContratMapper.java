package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.dto.ContratDTO;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ContratMapper {

    private final PaiementMapper paiementMapper;

    public ContratDTO toDTO(Contrat entity) {
        if (entity == null) {
            return null;
        }
        ContratDTO dto = new ContratDTO();
        dto.setIdContrat(entity.getIdContrat());
        dto.setDateSignature(entity.getDateSignature());
        dto.setMontantTotal(entity.getMontantTotal());
        dto.setValide(entity.isValide());
        dto.setIdReservation(entity.getReservation() == null ? null : entity.getReservation().getIdReservation());
        dto.setPaiements(entity.getPaiements().stream().map(paiementMapper::toDTO).toList());
        return dto;
    }

    public Contrat toEntity(ContratDTO dto) {
        Contrat entity = new Contrat();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(ContratDTO dto, Contrat entity) {
        entity.setDateSignature(dto.getDateSignature());
        entity.setMontantTotal(dto.getMontantTotal());
        entity.setValide(dto.isValide());
    }
}
