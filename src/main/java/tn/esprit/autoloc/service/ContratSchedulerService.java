package tn.esprit.autoloc.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.dto.ContratEcheanceDTO;
import tn.esprit.autoloc.repository.IContratRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class ContratSchedulerService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");

    private final IContratRepository contratRepository;

    /** Tous les jours à 07h00 (heure tunisienne). */
    @Scheduled(cron = "${autoloc.scheduling.contrats.cron:0 0 7 * * *}", zone = "Africa/Tunis")
    @Transactional(readOnly = true)
    public void identifierContratsArrivantAEcheance() {
        LocalDate aujourdHui = LocalDate.now(ZONE);
        List<ContratEcheanceDTO> contrats = trouverContratsArrivantAEcheance(aujourdHui);
        log.info("Contrats arrivant à échéance sous 48 h : {}", contrats.size());
        for (ContratEcheanceDTO contrat : contrats) {
            log.info("Contrat {} (réservation {}) : échéance le {}",
                    contrat.idContrat(), contrat.idReservation(), contrat.dateEcheance());
        }
    }

    /**
     * Contrat n'a pas de date de fin propre : l'échéance est celle de sa réservation.
     * Avec des LocalDate, la fenêtre couvre les dates J à J+2 incluses.
     * Seuls les contrats valides et les réservations confirmées sont concernés.
     */
    @Transactional(readOnly = true)
    public List<ContratEcheanceDTO> trouverContratsArrivantAEcheance(LocalDate dateReference) {
        Objects.requireNonNull(dateReference, "La date de référence est obligatoire");
        return contratRepository.findContratsArrivantAEcheance(
                StatutReservation.CONFIRMEE, dateReference, dateReference.plusDays(2));
    }
}
