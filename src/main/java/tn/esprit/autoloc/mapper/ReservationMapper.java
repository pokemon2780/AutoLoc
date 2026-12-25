package tn.esprit.autoloc.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.dto.ReservationDTO;
import tn.esprit.autoloc.dto.ReservationResponseDTO;

@Component
public class ReservationMapper {

    public ReservationDTO toDTO(Reservation entity) {
        if (entity == null) {
            return null;
        }
        ReservationDTO dto = new ReservationDTO();
        dto.setIdReservation(entity.getIdReservation());
        dto.setDateDebut(entity.getDateDebut());
        dto.setDateFin(entity.getDateFin());
        dto.setStatut(entity.getStatut());
        dto.setIdClient(entity.getClient() == null ? null : entity.getClient().getIdClient());
        dto.setIdVehicule(entity.getVehicule() == null ? null : entity.getVehicule().getIdVehicule());
        return dto;
    }

    public Reservation toEntity(ReservationDTO dto) {
        Reservation entity = new Reservation();
        updateEntity(dto, entity);
        return entity;
    }

    // Ne remplace ni l'identifiant ni les associations JPA.
    public void updateEntity(ReservationDTO dto, Reservation entity) {
        entity.setDateDebut(dto.getDateDebut());
        entity.setDateFin(dto.getDateFin());
        entity.setStatut(dto.getStatut());
    }

    public ReservationResponseDTO toResponseDTO(Reservation entity) {
        if (entity == null) {
            return null;
        }
        ReservationResponseDTO dto = new ReservationResponseDTO();
        dto.setIdReservation(entity.getIdReservation());
        dto.setDateDebut(entity.getDateDebut());
        dto.setDateFin(entity.getDateFin());
        dto.setStatut(entity.getStatut());
        dto.setIdClient(entity.getClient() == null ? null : entity.getClient().getIdClient());
        dto.setIdVehicule(entity.getVehicule() == null ? null : entity.getVehicule().getIdVehicule());
        dto.setIdContrat(entity.getContrat() == null ? null : entity.getContrat().getIdContrat());
        return dto;
    }
}
