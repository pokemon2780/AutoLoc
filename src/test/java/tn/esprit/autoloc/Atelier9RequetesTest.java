package tn.esprit.autoloc;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.autoloc.domain.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.hasSize;

@SpringBootTest(properties = {
        "autoloc.scheduling.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:autoloc-atelier9;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class Atelier9RequetesTest {

    private static final LocalDate DEBUT = LocalDate.of(2030, 5, 10);
    private static final LocalDate FIN = DEBUT.plusDays(4);

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private EntityManager em;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void keywordContratsClientParNomPrenomIgnoreCasseEtInclutHomonymes() throws Exception {
        Client c1 = client("Ben Salah", "Ahmed");
        Client c2 = client("BEN SALAH", "AHMED");
        Client autrePrenom = client("Ben Salah", "Ali");
        Contrat premier = contrat(reservation(c1, null, DEBUT, FIN, StatutReservation.CONFIRMEE), 100, true);
        Contrat second = contrat(reservation(c2, null, DEBUT, FIN, StatutReservation.CONFIRMEE), 150, true);
        contrat(reservation(autrePrenom, null, DEBUT, FIN, StatutReservation.CONFIRMEE), 200, true);
        flush();
        mvc.perform(get("/contrats/par-client").param("nom", "  ben salah  ").param("prenom", "ahmed"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].idContrat").value(premier.getIdContrat()))
                .andExpect(jsonPath("$[1].idContrat").value(second.getIdContrat()))
                .andExpect(jsonPath("$[0].reservation").doesNotExist());
        mvc.perform(get("/contrats/par-client").param("nom", "Personne").param("prenom", "Inconnue"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void keywordReservationsFiltrentClientVehiculeDatesInclusesEtTriDesc() throws Exception {
        Client c = client("Client", "Recherche");
        Client autre = client("Autre", "Client");
        Vehicule v = vehicule(null, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        Vehicule v2 = vehicule(null, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        Reservation ancienne = reservation(c, v, DEBUT.minusDays(4), DEBUT, StatutReservation.TERMINEE);
        Reservation recente = reservation(c, v, DEBUT, FIN, StatutReservation.CONFIRMEE);
        reservation(c, v, DEBUT, FIN.plusDays(1), StatutReservation.CONFIRMEE);
        reservation(c, v, DEBUT.minusDays(3), DEBUT.minusDays(1), StatutReservation.TERMINEE);
        reservation(autre, v, DEBUT, FIN, StatutReservation.CONFIRMEE);
        reservation(c, v2, DEBUT, FIN, StatutReservation.CONFIRMEE);
        flush();
        mvc.perform(get("/reservations/recherche").param("idClient", c.getIdClient().toString())
                        .param("idVehicule", v.getIdVehicule().toString())
                        .param("dateDebut", DEBUT.toString()).param("dateFin", FIN.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].idReservation").value(recente.getIdReservation()))
                .andExpect(jsonPath("$[1].idReservation").value(ancienne.getIdReservation()));
    }

    @Test
    void keywordAgencesContratMontantStrictementSuperieurSansDoublons() throws Exception {
        Agence eligible = agence("A", "Tunis");
        Agence justeEgale = agence("B", "Tunis");
        agence("Sans contrat", "Tunis");
        Vehicule v = vehicule(eligible, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        Vehicule v2 = vehicule(justeEgale, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        contrat(reservation(null, v, DEBUT, FIN, StatutReservation.CONFIRMEE), 501, true);
        contrat(reservation(null, v, DEBUT, FIN, StatutReservation.CONFIRMEE), 700, true);
        contrat(reservation(null, v2, DEBUT, FIN, StatutReservation.CONFIRMEE), 500, true);
        flush();
        mvc.perform(get("/agences/contrats-superieurs").param("montant", "500"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].idAgence").value(eligible.getIdAgence()));
    }

    @Test
    void jpqlDisponibilitesExcluentChevauchementsEtMauvaisStatutsVilleCategorie() throws Exception {
        Agence tunis = agence("Tunis", "Tunis");
        Agence sfax = agence("Sfax", "Sfax");
        Vehicule libre = vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        Vehicule annule = vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        Vehicule bloque = vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        Vehicule attente = vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        Vehicule borne = vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.MAINTENANCE);
        vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.LOUE);
        vehicule(sfax, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        vehicule(tunis, CategorieVehicule.SUV, StatutVehicule.DISPONIBLE);
        vehicule(null, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        reservation(null, libre, FIN.plusDays(1), FIN.plusDays(3), StatutReservation.CONFIRMEE);
        reservation(null, libre, DEBUT, FIN, StatutReservation.TERMINEE);
        reservation(null, annule, DEBUT, FIN, StatutReservation.ANNULEE);
        reservation(null, bloque, DEBUT.minusDays(1), FIN.plusDays(1), StatutReservation.CONFIRMEE);
        reservation(null, attente, DEBUT.plusDays(1), FIN, StatutReservation.EN_ATTENTE);
        reservation(null, borne, DEBUT.minusDays(2), DEBUT, StatutReservation.CONFIRMEE);
        flush();
        mvc.perform(get("/vehicules/disponibles").param("ville", "tunis").param("categorie", "CITADINE")
                        .param("dateDebut", DEBUT.toString()).param("dateFin", FIN.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].idVehicule").value(libre.getIdVehicule()))
                .andExpect(jsonPath("$[1].idVehicule").value(annule.getIdVehicule()))
                .andExpect(jsonPath("$[0].agence").doesNotExist());
    }

    @Test
    void jpqlChiffreAffairesAdditionneChaqueContratEtInclutAgenceSansContrat() throws Exception {
        Agence a = agence("Agence A", "Tunis");
        Agence b = agence("Agence B", "Sfax");
        Agence vide = agence("Agence vide", "Tunis");
        Vehicule v = vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        Vehicule w = vehicule(a, CategorieVehicule.SUV, StatutVehicule.DISPONIBLE);
        Vehicule x = vehicule(b, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
        contrat(reservation(null, v, DEBUT, FIN, StatutReservation.CONFIRMEE), 200, true);
        contrat(reservation(null, w, DEBUT, FIN, StatutReservation.CONFIRMEE), 200, true);
        contrat(reservation(null, w, DEBUT, FIN, StatutReservation.TERMINEE), 100, false);
        contrat(reservation(null, x, DEBUT, FIN, StatutReservation.CONFIRMEE), 120, true);
        contrat(reservation(null, null, DEBUT, FIN, StatutReservation.CONFIRMEE), 900, true);
        flush();
        mvc.perform(get("/agences/chiffre-affaires"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].idAgence").value(a.getIdAgence()))
                .andExpect(jsonPath("$[0].chiffreAffaires").value(org.hamcrest.Matchers.is(500.0), Double.class))
                .andExpect(jsonPath("$[1].idAgence").value(b.getIdAgence()))
                .andExpect(jsonPath("$[1].chiffreAffaires").value(org.hamcrest.Matchers.is(120.0), Double.class))
                .andExpect(jsonPath("$[2].idAgence").value(vide.getIdAgence()))
                .andExpect(jsonPath("$[2].chiffreAffaires").value(org.hamcrest.Matchers.is(0.0), Double.class));
    }

    @Test
    void jpqlEcheancesFenetreDynamiqueEnHeuresAvecDatesCiviles() throws Exception {
        LocalDate jour = LocalDate.now(ZoneId.of("Africa/Tunis"));
        Contrat aujourdHui = contratEcheance(jour, StatutReservation.CONFIRMEE, true);
        Contrat demain = contratEcheance(jour.plusDays(1), StatutReservation.CONFIRMEE, true);
        Contrat dansDeuxJours = contratEcheance(jour.plusDays(2), StatutReservation.CONFIRMEE, true);
        contratEcheance(jour.plusDays(3), StatutReservation.CONFIRMEE, true);
        contratEcheance(jour.minusDays(1), StatutReservation.CONFIRMEE, true);
        contratEcheance(jour.plusDays(1), StatutReservation.ANNULEE, true);
        contratEcheance(jour.plusDays(1), StatutReservation.CONFIRMEE, false);
        flush();
        mvc.perform(get("/contrats/echeances").param("heures", "24"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].idContrat").value(aujourdHui.getIdContrat()))
                .andExpect(jsonPath("$[1].idContrat").value(demain.getIdContrat()));
        mvc.perform(get("/contrats/echeances").param("heures", "48"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[2].idContrat").value(dansDeuxJours.getIdContrat()));
    }

    @Test
    void jpqlTop5ClasseParNombreEtLimiteEnBaseAvecDepartageParId() throws Exception {
        Client[] clients = new Client[7];
        int[] nombres = {1, 4, 6, 4, 3, 7, 0};
        for (int i = 0; i < clients.length; i++) {
            clients[i] = client("Nom" + i, "Client");
            for (int j = 0; j < nombres[i]; j++) {
                reservation(clients[i], null, DEBUT, FIN, StatutReservation.CONFIRMEE);
            }
        }
        flush();
        mvc.perform(get("/clients/top5"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].idClient").value(clients[5].getIdClient()))
                .andExpect(jsonPath("$[0].nombreReservations").value(7))
                .andExpect(jsonPath("$[1].idClient").value(clients[2].getIdClient()))
                .andExpect(jsonPath("$[2].idClient").value(clients[1].getIdClient()))
                .andExpect(jsonPath("$[3].idClient").value(clients[3].getIdClient()))
                .andExpect(jsonPath("$[4].idClient").value(clients[4].getIdClient()));
    }

    @Test
    void parametresInvalidesSontRejetesParApi() throws Exception {
        mvc.perform(get("/contrats/par-client").param("nom", " ").param("prenom", "Ahmed"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/reservations/recherche").param("idClient", "0").param("idVehicule", "1")
                        .param("dateDebut", DEBUT.toString()).param("dateFin", FIN.toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/agences/contrats-superieurs").param("montant", "-1"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/vehicules/disponibles").param("ville", "Tunis").param("categorie", "SUV")
                        .param("dateDebut", FIN.toString()).param("dateFin", DEBUT.toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/contrats/echeances").param("heures", "0"))
                .andExpect(status().isBadRequest());
    }

    private Client client(String nom, String prenom) {
        Client c = new Client();
        c.setNom(nom);
        c.setPrenom(prenom);
        em.persist(c);
        return c;
    }

    private Agence agence(String nom, String ville) {
        Agence a = new Agence();
        a.setNom(nom);
        a.setVille(ville);
        em.persist(a);
        return a;
    }

    private Vehicule vehicule(Agence a, CategorieVehicule categorie, StatutVehicule statut) {
        Vehicule v = new Vehicule();
        v.setImmatriculation("A9-" + UUID.randomUUID().toString().substring(0, 8));
        v.setMarque("Renault");
        v.setModele("Clio");
        v.setTarifJournalier(BigDecimal.valueOf(100));
        v.setCategorie(categorie);
        v.setStatut(statut);
        v.setAgence(a);
        em.persist(v);
        return v;
    }

    private Reservation reservation(Client c, Vehicule v, LocalDate debut, LocalDate fin,
                                    StatutReservation statut) {
        Reservation r = new Reservation();
        r.setClient(c);
        r.setVehicule(v);
        r.setDateDebut(debut);
        r.setDateFin(fin);
        r.setStatut(statut);
        em.persist(r);
        return r;
    }

    private Contrat contrat(Reservation r, int montant, boolean valide) {
        Contrat c = new Contrat();
        c.setMontantTotal(BigDecimal.valueOf(montant));
        c.setDateSignature(r.getDateDebut());
        c.setValide(valide);
        c.setReservation(r);
        r.setContrat(c);
        em.persist(c);
        return c;
    }

    private Contrat contratEcheance(LocalDate fin, StatutReservation statut, boolean valide) {
        return contrat(reservation(null, null, fin.minusDays(2), fin, statut), 200, valide);
    }

    private void flush() {
        em.flush();
        em.clear();
    }
}
