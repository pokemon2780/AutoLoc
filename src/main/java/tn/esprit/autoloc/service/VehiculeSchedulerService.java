package tn.esprit.autoloc.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.dto.ClotureLocationsDTO;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class VehiculeSchedulerService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");

    private final IReservationRepository reservationRepository;
    private final IVehiculeRepository vehiculeRepository;

    /** Tous les jours à 01h00 (heure tunisienne). */
    @Scheduled(cron = "${autoloc.scheduling.vehicules.cron:0 0 1 * * *}", zone = "Africa/Tunis")
    @Transactional
    public void cloturerLocationsTerminees() {
        LocalDate aujourdHui = LocalDate.now(ZONE);
        ClotureLocationsDTO bilan = cloturerLocations(aujourdHui);
        log.info("Clôture automatique du {} : {} réservation(s) terminée(s), {} véhicule(s) remis à DISPONIBLE",
                aujourdHui, bilan.reservationsTerminees(), bilan.vehiculesDisponibles());
    }

    /**
     * Les fins de location sont des dates (sans heure). Toute réservation confirmée
     * dont la date de fin est atteinte est clôturée, y compris en cas de rattrapage.
     */
    @Transactional
    public ClotureLocationsDTO cloturerLocations(LocalDate dateReference) {
        Objects.requireNonNull(dateReference, "La date de référence est obligatoire");
        List<Reservation> locations = reservationRepository.findAllByStatutAndDateFinLessThanEqual(
                StatutReservation.CONFIRMEE, dateReference);
        Map<Long, Vehicule> vehiculesConcernes = new LinkedHashMap<>();

        for (Reservation reservation : locations) {
            reservation.setStatut(StatutReservation.TERMINEE);
            Vehicule vehicule = reservation.getVehicule();
            if (vehicule != null) {
                vehiculesConcernes.put(vehicule.getIdVehicule(), vehicule);
            }
        }
        reservationRepository.saveAll(locations);

        List<Vehicule> vehiculesDisponibles = new ArrayList<>();
        for (Vehicule vehicule : vehiculesConcernes.values()) {
            if (vehicule.getStatut() == StatutVehicule.LOUE
                    && !reservationRepository
                    .existsByVehicule_IdVehiculeAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThan(
                            vehicule.getIdVehicule(), StatutReservation.CONFIRMEE, dateReference, dateReference)) {
                // Ne jamais libérer un véhicule en maintenance ou encore loué.
                vehicule.setStatut(StatutVehicule.DISPONIBLE);
                vehiculesDisponibles.add(vehicule);
            }
        }
        vehiculeRepository.saveAll(vehiculesDisponibles);
        return new ClotureLocationsDTO(locations.size(), vehiculesDisponibles.size());
    }
}
