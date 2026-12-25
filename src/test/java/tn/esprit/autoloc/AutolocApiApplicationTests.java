package tn.esprit.autoloc;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "autoloc.scheduling.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:autoloc-context;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AutolocApiApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Test
    void contextLoads() {
    }

    @Test
    void dtoEndpointsAndAssociations() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();

        long agence = create(mvc, "/agences", """
                {"nom":"Agence test","ville":"Tunis"}
                """, "idAgence");
        long client = create(mvc, "/clients", """
                {"nom":"Test","prenom":"Client","email":"client@example.com"}
                """, "idClient");
        long vehicule = create(mvc, "/vehicules", """
                {"immatriculation":"TEST-DTO","marque":"Peugeot","modele":"208","categorie":"CITADINE",
                 "tarifJournalier":90,"statut":"DISPONIBLE","idAgence":%d}
                """.formatted(agence), "idVehicule");

        mvc.perform(get("/vehicules/{id}", vehicule))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAgence").value(agence))
                .andExpect(jsonPath("$.agence").doesNotExist())
                .andExpect(jsonPath("$.reservations").doesNotExist());

        long employe = create(mvc, "/employes", """
                {"nom":"Test","prenom":"Employe","role":"AGENT","idAgence":%d}
                """.formatted(agence), "idEmploye");
        long equipement = create(mvc, "/equipements", """
                {"libelle":"GPS"}
                """, "idEquipement");

        long reservation = create(mvc, "/reservations", """
                {"dateDebut":"2026-11-02","dateFin":"2026-11-06","statut":"CONFIRMEE",
                 "idClient":%d,"idVehicule":%d}
                """.formatted(client, vehicule), "idReservation");
        mvc.perform(get("/reservations/{id}", reservation))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idClient").value(client))
                .andExpect(jsonPath("$.idVehicule").value(vehicule))
                .andExpect(jsonPath("$.client").doesNotExist());

        MvcResult contratResult = mvc.perform(post("/contrats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dateSignature":"2026-11-02","montantTotal":480,"valide":true,"idReservation":%d,
                                 "paiements":[{"montant":150,"datePaiement":"2026-11-02","modePaiement":"CARTE"}]}
                                """.formatted(reservation)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paiements[0].idPaiement").isNumber())
                .andExpect(jsonPath("$.paiements[0].contrat").doesNotExist())
                .andReturn();
        long contrat = identifier(contratResult, "$.idContrat");
        long paiement = identifier(contratResult, "$.paiements[0].idPaiement");

        mvc.perform(get("/paiements/{id}", paiement))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idContrat").value(contrat));
        mvc.perform(put("/contrats/{id}", contrat).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dateSignature":"2026-11-02","montantTotal":500,"valide":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paiements[0].idPaiement").value(paiement))
                .andExpect(jsonPath("$.idReservation").value(reservation));

        long maintenance = create(mvc, "/maintenances", """
                {"dateDebut":"2026-11-01","dateFin":"2026-11-03","description":"Vidange","idVehicule":%d}
                """.formatted(vehicule), "idMaintenance");
        mvc.perform(post("/maintenances").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dateDebut":"2026-11-04","dateFin":"2026-11-01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs.periodeValide").exists());

        mvc.perform(delete("/maintenances/{id}", maintenance)).andExpect(status().isNoContent());
        mvc.perform(delete("/contrats/{id}", contrat)).andExpect(status().isNoContent());
        mvc.perform(get("/paiements/{id}", paiement)).andExpect(status().isNotFound());
        mvc.perform(delete("/reservations/{id}", reservation)).andExpect(status().isNoContent());
        mvc.perform(delete("/equipements/{id}", equipement)).andExpect(status().isNoContent());
        mvc.perform(delete("/employes/{id}", employe)).andExpect(status().isNoContent());
        mvc.perform(delete("/vehicules/{id}", vehicule)).andExpect(status().isNoContent());
        mvc.perform(delete("/clients/{id}", client)).andExpect(status().isNoContent());
        mvc.perform(delete("/agences/{id}", agence)).andExpect(status().isNoContent());
    }

    private long create(MockMvc mvc, String route, String body, String idField) throws Exception {
        MvcResult result = mvc.perform(post(route).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$." + idField).isNumber())
                .andReturn();
        return identifier(result, "$." + idField);
    }

    private long identifier(MvcResult result, String path) throws Exception {
        Number value = JsonPath.read(result.getResponse().getContentAsString(), path);
        return value.longValue();
    }
}
