package tn.esprit.autoloc;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "autoloc.scheduling.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:autoloc-atelier7;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class Atelier7AffectationsTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private IReservationRepository reservations;
    @Autowired
    private IContratRepository contrats;
    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mvc;
    private String suffix;
    private LocalDate debut;
    private LocalDate fin;
    private LocalDate signature;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        suffix = UUID.randomUUID().toString().substring(0, 8);
        debut = LocalDate.of(2030, 1, 1).plusDays(10L * SEQUENCE.incrementAndGet());
        fin = debut.plusDays(3);
        signature = debut.minusDays(1);
    }

    @Test
    void affecteReservationAuClientEtPersisteLaCleEtrangere() throws Exception {
        long client = createClient("Client-" + suffix, "Salma", "a");
        long reservation = createReservation();

        mvc.perform(put("/reservations/{id}/affecter-client", reservation)
                        .param("nom", "  client-" + suffix + "  ").param("prenom", "salma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idReservation").value(reservation))
                .andExpect(jsonPath("$.idClient").value(client));

        mvc.perform(get("/reservations/{id}", reservation))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idClient").value(client));

        long autre = createClient("Autre-" + suffix, "Salma", "b");
        mvc.perform(put("/reservations/{id}/affecter-client", reservation)
                        .param("nom", "Autre-" + suffix).param("prenom", "Salma"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idClient").value(autre));

        assertEquals(autre, jdbc.queryForObject(
                "select id_client from reservation where id_reservation = ?", Long.class, reservation));
    }

    @Test
    void refuseLesClientsAmbigusEtIntrouvables() throws Exception {
        createClient("Homonyme-" + suffix, "Test", "a");
        createClient("Homonyme-" + suffix, "Test", "b");
        long reservation = createReservation();

        mvc.perform(put("/reservations/{id}/affecter-client", reservation)
                        .param("nom", "Homonyme-" + suffix).param("prenom", "Test"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.statut").value(409));
        mvc.perform(put("/reservations/{id}/affecter-client", reservation)
                        .param("nom", "Inexistant-" + suffix).param("prenom", "Test"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.statut").value(404));
        mvc.perform(put("/reservations/{id}/affecter-client", reservation)
                        .param("nom", " ").param("prenom", "Test"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.statut").value(400));
        mvc.perform(get("/reservations/{id}", reservation))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idClient").doesNotExist());
    }

    @Test
    void affecteEquipementSansDupliquerLaTableDeJointure() throws Exception {
        long vehicule = createVehicule("A7-" + suffix);
        long equipement = create("/equipements", """
                {"libelle":"GPS"}
                """, "idEquipement");
        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/vehicules/{vehicule}/equipements/{equipement}", vehicule, equipement))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.idsEquipements.length()").value(1))
                    .andExpect(jsonPath("$.idsEquipements[0]").value(equipement));
        }

        assertEquals(1, jdbc.queryForObject(
                "select count(*) from vehicule_equipement where id_vehicule = ? and id_equipement = ?",
                Integer.class, vehicule, equipement));
        mvc.perform(get("/vehicules/{id}", vehicule))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idsEquipements[0]").value(equipement));
        mvc.perform(put("/vehicules/{vehicule}/equipements/{equipement}", vehicule, Long.MAX_VALUE))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.statut").value(404));
    }

    @Test
    void affecteMaintenanceEtSynchroniseAncienVehicule() throws Exception {
        long vehicule = createVehicule("A7-" + suffix);
        long autre = createVehicule("B7-" + suffix);
        String description = "Vidange-" + suffix;
        long maintenance = createMaintenance(description);

        mvc.perform(put("/vehicules/affecter-maintenance")
                        .param("description", description).param("immatriculation", "a7-" + suffix))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idVehicule").value(vehicule))
                .andExpect(jsonPath("$.idsMaintenances[0]").value(maintenance));
        mvc.perform(get("/maintenances/{id}", maintenance))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idVehicule").value(vehicule));

        mvc.perform(put("/vehicules/affecter-maintenance")
                        .param("description", description).param("immatriculation", "B7-" + suffix))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idVehicule").value(autre))
                .andExpect(jsonPath("$.idsMaintenances[0]").value(maintenance));
        mvc.perform(get("/vehicules/{id}", vehicule))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idsMaintenances.length()").value(0));

        createMaintenance(description);
        mvc.perform(put("/vehicules/affecter-maintenance")
                        .param("description", description).param("immatriculation", "A7-" + suffix))
                .andExpect(status().isConflict());
    }

    @Test
    void affecteContratParDatesEtRespecteUnicite() throws Exception {
        long reservation = createReservation();
        long contrat = createContrat(signature);

        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/contrats/affecter-reservation")
                            .param("dateSignature", signature.toString())
                            .param("dateDebut", debut.toString()).param("dateFin", fin.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.idContrat").value(contrat))
                    .andExpect(jsonPath("$.idReservation").value(reservation));
        }
        mvc.perform(get("/contrats/{id}", contrat))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idReservation").value(reservation));

        LocalDate autreDate = signature.minusDays(1);
        createContrat(autreDate);
        mvc.perform(put("/contrats/affecter-reservation")
                        .param("dateSignature", autreDate.toString())
                        .param("dateDebut", debut.toString()).param("dateFin", fin.toString()))
                .andExpect(status().isConflict());
        mvc.perform(put("/contrats/affecter-reservation")
                        .param("dateSignature", signature.toString())
                        .param("dateDebut", fin.toString()).param("dateFin", debut.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refuseDesDatesAmbigues() throws Exception {
        createReservation();
        createReservation();
        createContrat(signature);

        mvc.perform(put("/contrats/affecter-reservation")
                        .param("dateSignature", signature.toString())
                        .param("dateDebut", debut.toString()).param("dateFin", fin.toString()))
                .andExpect(status().isConflict());
        mvc.perform(put("/contrats/affecter-reservation")
                        .param("dateSignature", signature.minusYears(50).toString())
                        .param("dateDebut", debut.toString()).param("dateFin", fin.toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void creeReservationEtContratDansLaMemeOperation() throws Exception {
        long client = createClient("Client-" + suffix, "Salma", "a");
        long vehicule = createVehicule("A7-" + suffix);
        long avantReservations = reservations.count();
        long avantContrats = contrats.count();

        MvcResult result = mvc.perform(post("/reservations/avec-contrat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(combined(client, vehicule, "360.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idClient").value(client))
                .andExpect(jsonPath("$.idVehicule").value(vehicule))
                .andExpect(jsonPath("$.idReservation").isNumber())
                .andExpect(jsonPath("$.idContrat").isNumber())
                .andReturn();
        long idReservation = id(result, "idReservation");
        long idContrat = id(result, "idContrat");

        assertEquals(avantReservations + 1, reservations.count());
        assertEquals(avantContrats + 1, contrats.count());
        mvc.perform(get("/contrats/{id}", idContrat))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idReservation").value(idReservation))
                .andExpect(jsonPath("$.montantTotal").value(360.00));
        mvc.perform(get("/reservations/{id}", idReservation))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idClient").value(client));
    }

    @Test
    void creationInvalideOuClientAbsentNeCreeRien() throws Exception {
        long client = createClient("Client-" + suffix, "Salma", "a");
        long vehicule = createVehicule("A7-" + suffix);
        long avantReservations = reservations.count();
        long avantContrats = contrats.count();

        mvc.perform(post("/reservations/avec-contrat").contentType(MediaType.APPLICATION_JSON)
                        .content(combined(client, vehicule, "-1")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs.montantTotal").exists());
        mvc.perform(post("/reservations/avec-contrat").contentType(MediaType.APPLICATION_JSON)
                        .content(combined(Long.MAX_VALUE, vehicule, "360")))
                .andExpect(status().isNotFound());
        assertEquals(avantReservations, reservations.count());
        assertEquals(avantContrats, contrats.count());
    }

    @Test
    void creationContratEchoueeAnnuleLaReservationDejaInseree() throws Exception {
        long client = createClient("Client-" + suffix, "Salma", "a");
        long vehicule = createVehicule("A7-" + suffix);
        long avantReservations = reservations.count();
        long avantContrats = contrats.count();

        // Contrainte volontairement créée dans H2 uniquement pour provoquer un échec
        // après l'insertion de la réservation et tester le rollback transactionnel.
        jdbc.execute("alter table contrat add constraint a7_test_rollback check (montant_total <> 987654.32)");
        try {
            mvc.perform(post("/reservations/avec-contrat").contentType(MediaType.APPLICATION_JSON)
                            .content(combined(client, vehicule, "987654.32")))
                    .andExpect(status().isConflict());
            assertEquals(avantReservations, reservations.count());
            assertEquals(avantContrats, contrats.count());
        } finally {
            jdbc.execute("alter table contrat drop constraint a7_test_rollback");
        }
    }

    private String combined(long client, long vehicule, String montant) {
        return """
                {"dateDebut":"%s","dateFin":"%s","statut":"CONFIRMEE","idClient":%d,"idVehicule":%d,
                 "dateSignature":"%s","montantTotal":%s,"valide":true}
                """.formatted(debut, fin, client, vehicule, signature, montant);
    }

    private long createClient(String nom, String prenom, String emailSuffix) throws Exception {
        return create("/clients", """
                {"nom":"%s","prenom":"%s","email":"%s-%s@example.com"}
                """.formatted(nom, prenom, suffix, emailSuffix), "idClient");
    }

    private long createVehicule(String immatriculation) throws Exception {
        return create("/vehicules", """
                {"immatriculation":"%s","marque":"Peugeot","modele":"208","categorie":"CITADINE",
                 "tarifJournalier":90,"statut":"DISPONIBLE"}
                """.formatted(immatriculation), "idVehicule");
    }

    private long createReservation() throws Exception {
        return create("/reservations", """
                {"dateDebut":"%s","dateFin":"%s","statut":"EN_ATTENTE"}
                """.formatted(debut, fin), "idReservation");
    }

    private long createMaintenance(String description) throws Exception {
        return create("/maintenances", """
                {"dateDebut":"%s","dateFin":"%s","description":"%s"}
                """.formatted(debut, fin, description), "idMaintenance");
    }

    private long createContrat(LocalDate dateSignature) throws Exception {
        return create("/contrats", """
                {"dateSignature":"%s","montantTotal":200,"valide":true}
                """.formatted(dateSignature), "idContrat");
    }

    private long create(String route, String body, String field) throws Exception {
        MvcResult result = mvc.perform(post(route).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return id(result, field);
    }

    private long id(MvcResult result, String field) throws Exception {
        Number value = JsonPath.read(result.getResponse().getContentAsString(), "$." + field);
        return value.longValue();
    }
}
