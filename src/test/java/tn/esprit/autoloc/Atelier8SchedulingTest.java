package tn.esprit.autoloc;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.CategorieVehicule;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.dto.ClotureLocationsDTO;
import tn.esprit.autoloc.dto.ContratEcheanceDTO;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.service.ContratSchedulerService;
import tn.esprit.autoloc.service.VehiculeSchedulerService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "autoloc.scheduling.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:autoloc-atelier8;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class Atelier8SchedulingTest {

    private static final LocalDate REFERENCE = LocalDate.of(2030, 6, 10);

    @Autowired
    private ContratSchedulerService contratScheduler;
    @Autowired
    private VehiculeSchedulerService vehiculeScheduler;
    @Autowired
    private IContratRepository contrats;
    @Autowired
    private IReservationRepository reservations;
    @Autowired
    private IVehiculeRepository vehicules;
    @Autowired
    private EntityManager entityManager;

    @Test
    void detecteContratsValidesDansFenetreJPlusDeuxIncluse() {
        Long idAujourdHui = creerContrat(REFERENCE, StatutReservation.CONFIRMEE, true);
        Long idDemain = creerContrat(REFERENCE.plusDays(1), StatutReservation.CONFIRMEE, true);
        Long idApresDemain = creerContrat(REFERENCE.plusDays(2), StatutReservation.CONFIRMEE, true);
        creerContrat(REFERENCE.minusDays(1), StatutReservation.CONFIRMEE, true);
        creerContrat(REFERENCE.plusDays(3), StatutReservation.CONFIRMEE, true);
        creerContrat(REFERENCE.plusDays(1), StatutReservation.ANNULEE, true);
        creerContrat(REFERENCE.plusDays(1), StatutReservation.TERMINEE, true);
        creerContrat(REFERENCE.plusDays(1), StatutReservation.EN_ATTENTE, true);
        creerContrat(REFERENCE.plusDays(1), StatutReservation.CONFIRMEE, false);
        Contrat sansReservation = new Contrat();
        sansReservation.setValide(true);
        contrats.saveAndFlush(sansReservation);
        entityManager.clear();

        List<ContratEcheanceDTO> resultats = contratScheduler.trouverContratsArrivantAEcheance(REFERENCE);

        assertEquals(List.of(idAujourdHui, idDemain, idApresDemain),
                resultats.stream().map(ContratEcheanceDTO::idContrat).toList());
        assertEquals(List.of(REFERENCE, REFERENCE.plusDays(1), REFERENCE.plusDays(2)),
                resultats.stream().map(ContratEcheanceDTO::dateEcheance).toList());
        assertTrue(resultats.stream().allMatch(dto -> dto.idReservation() != null));
    }

    @Test
    void neModifiePasLesContratsLorsDeLaDetection() {
        Long id = creerContrat(REFERENCE.plusDays(1), StatutReservation.CONFIRMEE, true);
        entityManager.clear();

        assertEquals(1, contratScheduler.trouverContratsArrivantAEcheance(REFERENCE).size());
        entityManager.flush();
        entityManager.clear();

        Contrat contrat = contrats.findById(id).orElseThrow();
        assertTrue(contrat.isValide());
        assertEquals(StatutReservation.CONFIRMEE, contrat.getReservation().getStatut());
    }

    @Test
    void clotureLocationsEchuesEtEnRetardPuisLibereLesVehicules() {
        Vehicule v1 = creerVehicule(StatutVehicule.LOUE);
        Vehicule v2 = creerVehicule(StatutVehicule.LOUE);
        Long r1 = creerReservation(v1, REFERENCE.minusDays(4), REFERENCE, StatutReservation.CONFIRMEE);
        Long r2 = creerReservation(v2, REFERENCE.minusDays(5), REFERENCE.minusDays(1), StatutReservation.CONFIRMEE);
        entityManager.clear();

        ClotureLocationsDTO bilan = vehiculeScheduler.cloturerLocations(REFERENCE);
        entityManager.flush();
        entityManager.clear();

        assertEquals(new ClotureLocationsDTO(2, 2), bilan);
        assertEquals(StatutReservation.TERMINEE, statutReservation(r1));
        assertEquals(StatutReservation.TERMINEE, statutReservation(r2));
        assertEquals(StatutVehicule.DISPONIBLE, statutVehicule(v1.getIdVehicule()));
        assertEquals(StatutVehicule.DISPONIBLE, statutVehicule(v2.getIdVehicule()));
        assertEquals(new ClotureLocationsDTO(0, 0), vehiculeScheduler.cloturerLocations(REFERENCE));
    }

    @Test
    void ignoreLesReservationsNonConfirmeesOuNonEchues() {
        Vehicule v = creerVehicule(StatutVehicule.LOUE);
        Long future = creerReservation(v, REFERENCE, REFERENCE.plusDays(2), StatutReservation.CONFIRMEE);
        Long annulee = creerReservation(v, REFERENCE.minusDays(2), REFERENCE, StatutReservation.ANNULEE);
        Long attente = creerReservation(v, REFERENCE.minusDays(2), REFERENCE, StatutReservation.EN_ATTENTE);
        Long terminee = creerReservation(v, REFERENCE.minusDays(2), REFERENCE, StatutReservation.TERMINEE);
        Long sansDate = creerReservation(v, REFERENCE.minusDays(2), null, StatutReservation.CONFIRMEE);
        entityManager.clear();

        assertEquals(new ClotureLocationsDTO(0, 0), vehiculeScheduler.cloturerLocations(REFERENCE));
        entityManager.flush();
        entityManager.clear();

        assertEquals(StatutReservation.CONFIRMEE, statutReservation(future));
        assertEquals(StatutReservation.ANNULEE, statutReservation(annulee));
        assertEquals(StatutReservation.EN_ATTENTE, statutReservation(attente));
        assertEquals(StatutReservation.TERMINEE, statutReservation(terminee));
        assertEquals(StatutReservation.CONFIRMEE, statutReservation(sansDate));
        assertEquals(StatutVehicule.LOUE, statutVehicule(v.getIdVehicule()));
    }

    @Test
    void neLiberePasUnVehiculeEnMaintenanceOuEncoreEnLocation() {
        Vehicule enMaintenance = creerVehicule(StatutVehicule.MAINTENANCE);
        Vehicule encoreLoue = creerVehicule(StatutVehicule.LOUE);
        Long finMaintenance = creerReservation(enMaintenance, REFERENCE.minusDays(4),
                REFERENCE, StatutReservation.CONFIRMEE);
        Long finLocation = creerReservation(encoreLoue, REFERENCE.minusDays(4),
                REFERENCE, StatutReservation.CONFIRMEE);
        Long autreLocation = creerReservation(encoreLoue, REFERENCE, REFERENCE.plusDays(2),
                StatutReservation.CONFIRMEE);
        entityManager.clear();

        assertEquals(new ClotureLocationsDTO(2, 0), vehiculeScheduler.cloturerLocations(REFERENCE));
        entityManager.flush();
        entityManager.clear();

        assertEquals(StatutReservation.TERMINEE, statutReservation(finMaintenance));
        assertEquals(StatutReservation.TERMINEE, statutReservation(finLocation));
        assertEquals(StatutReservation.CONFIRMEE, statutReservation(autreLocation));
        assertEquals(StatutVehicule.MAINTENANCE, statutVehicule(enMaintenance.getIdVehicule()));
        assertEquals(StatutVehicule.LOUE, statutVehicule(encoreLoue.getIdVehicule()));
    }

    @Test
    void prochaineLocationFutureNeBloquePasLaDisponibiliteEtVehiculeCompteUneFois() {
        Vehicule v = creerVehicule(StatutVehicule.LOUE);
        creerReservation(v, REFERENCE.minusDays(4), REFERENCE.minusDays(1), StatutReservation.CONFIRMEE);
        creerReservation(v, REFERENCE.minusDays(2), REFERENCE, StatutReservation.CONFIRMEE);
        Long future = creerReservation(v, REFERENCE.plusDays(2), REFERENCE.plusDays(5),
                StatutReservation.CONFIRMEE);
        entityManager.clear();

        assertEquals(new ClotureLocationsDTO(2, 1), vehiculeScheduler.cloturerLocations(REFERENCE));
        entityManager.flush();
        entityManager.clear();

        assertEquals(StatutVehicule.DISPONIBLE, statutVehicule(v.getIdVehicule()));
        assertEquals(StatutReservation.CONFIRMEE, statutReservation(future));
    }

    @Test
    void clotureUneReservationConfirmeeSansVehiculeSansErreur() {
        Long id = creerReservation(null, REFERENCE.minusDays(2), REFERENCE, StatutReservation.CONFIRMEE);
        entityManager.clear();

        assertEquals(new ClotureLocationsDTO(1, 0), vehiculeScheduler.cloturerLocations(REFERENCE));
        entityManager.flush();
        entityManager.clear();

        assertEquals(StatutReservation.TERMINEE, statutReservation(id));
    }

    private Long creerContrat(LocalDate dateFin, StatutReservation statut, boolean valide) {
        Long id = creerReservation(null, dateFin.minusDays(2), dateFin, statut);
        Reservation reservation = reservations.findById(id).orElseThrow();
        Contrat contrat = new Contrat();
        contrat.setDateSignature(dateFin.minusDays(3));
        contrat.setMontantTotal(BigDecimal.valueOf(200));
        contrat.setValide(valide);
        contrat.setReservation(reservation);
        reservation.setContrat(contrat);
        return contrats.saveAndFlush(contrat).getIdContrat();
    }

    private Vehicule creerVehicule(StatutVehicule statut) {
        Vehicule vehicule = new Vehicule();
        vehicule.setImmatriculation("A8-" + UUID.randomUUID().toString().substring(0, 8));
        vehicule.setMarque("Peugeot");
        vehicule.setModele("208");
        vehicule.setCategorie(CategorieVehicule.CITADINE);
        vehicule.setTarifJournalier(BigDecimal.valueOf(100));
        vehicule.setStatut(statut);
        return vehicules.saveAndFlush(vehicule);
    }

    private Long creerReservation(Vehicule vehicule, LocalDate dateDebut, LocalDate dateFin,
                                  StatutReservation statut) {
        Reservation reservation = new Reservation();
        reservation.setVehicule(vehicule);
        reservation.setDateDebut(dateDebut);
        reservation.setDateFin(dateFin);
        reservation.setStatut(statut);
        return reservations.saveAndFlush(reservation).getIdReservation();
    }

    private StatutReservation statutReservation(Long id) {
        return reservations.findById(id).orElseThrow().getStatut();
    }

    private StatutVehicule statutVehicule(Long id) {
        return vehicules.findById(id).orElseThrow().getStatut();
    }
}
