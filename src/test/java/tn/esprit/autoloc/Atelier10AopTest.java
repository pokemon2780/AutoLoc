package tn.esprit.autoloc;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.autoloc.aspect.ServiceLoggingAspect;
import tn.esprit.autoloc.dto.ClientDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.repository.IClientRepository;
import tn.esprit.autoloc.service.ContratSchedulerService;
import tn.esprit.autoloc.service.IClientService;
import tn.esprit.autoloc.service.IContratService;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "autoloc.scheduling.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:autoloc-atelier10;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class Atelier10AopTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private IClientService clientService;
    @Autowired
    private IContratService contratService;
    @Autowired
    private ContratSchedulerService contratScheduler;
    @Autowired
    private IClientRepository clientRepository;

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;
    private Level previousLevel;
    private MockMvc mvc;

    @BeforeEach
    void preparation() {
        logger = (Logger) LoggerFactory.getLogger(ServiceLoggingAspect.class);
        previousLevel = logger.getLevel();
        logger.setLevel(Level.INFO);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @AfterEach
    void nettoyage() {
        logger.detachAppender(appender);
        logger.setLevel(previousLevel);
        appender.stop();
    }

    @Test
    void configurationActiveLesProxiesDesServices() {
        assertTrue(AopUtils.isAopProxy(clientService));
        assertTrue(AopUtils.isCglibProxy(clientService));
        assertTrue(AopUtils.isAopProxy(contratService));
        assertTrue(AopUtils.isAopProxy(contratScheduler));
    }

    @Test
    void endpointReussiDeclencheLesQuatreTypesEtPreserveLaReponse() throws Exception {
        mvc.perform(get("/clients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        assertSequence("ClientServiceImpl.findAll", false);
    }

    @Test
    void endpointInvalideDeclencheAfterThrowingEtConserveLeStatut400() throws Exception {
        // L'exception est produite dans le service, pas lors du binding du contrôleur.
        mvc.perform(get("/contrats/echeances").param("heures", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statut").value(400));

        assertSequence("ContratServiceImpl.rechercherContratsSousHeures", true);
        assertTrue(messages().stream().anyMatch(s -> s.contains("exception=IllegalArgumentException")));
    }

    @Test
    void neMasquePasLesExceptionsMetier() {
        assertThrows(ResourceNotFoundException.class,
                () -> clientService.findById(Long.MAX_VALUE));
        assertSequence("ClientServiceImpl.findById", true);
        assertTrue(messages().stream().anyMatch(s -> s.contains("exception=ResourceNotFoundException")));
    }

    @Test
    void aroundExecuteUneSeuleFoisEtNeJournalisePasLesDonneesDuClient() {
        long avant = clientRepository.count();
        ClientDTO dto = new ClientDTO();
        dto.setNom("Confidentiel-AOP");
        dto.setPrenom("Test");
        dto.setEmail("confidentiel-aop@example.test");

        ClientDTO resultat = clientService.create(dto);
        assertNotNull(resultat.getIdClient());
        assertEquals("Confidentiel-AOP", resultat.getNom());
        assertEquals(avant + 1, clientRepository.count());

        assertSequence("ClientServiceImpl.create", false);
        assertFalse(messages().stream().anyMatch(s -> s.contains("Confidentiel-AOP")
                || s.contains("confidentiel-aop@example.test")));
    }

    @Test
    void lesMethodesVoidReussiesDeclenchentAfterReturning() {
        ClientDTO dto = new ClientDTO();
        dto.setNom("Suppression-AOP");
        dto.setPrenom("Test");
        dto.setEmail("suppression-aop@example.test");
        Long id = clientService.create(dto).getIdClient();
        appender.list.clear();

        clientService.deleteById(id);

        assertFalse(clientRepository.existsById(id));
        assertSequence("ClientServiceImpl.deleteById", false);
    }

    @Test
    void repositoryNonIntercepteParLePointcut() {
        clientRepository.count();
        assertTrue(messages().isEmpty());
    }

    @Test
    void aspectCouvreLesServicesPlanifiesSansIntercepterLeursAutoAppels() {
        contratScheduler.identifierContratsArrivantAEcheance();
        assertSequence("ContratSchedulerService.identifierContratsArrivantAEcheance", false);
        // Un auto-appel interne ne repasse pas par le proxy Spring.
        assertFalse(messages().stream().anyMatch(s -> s.contains("trouverContratsArrivantAEcheance")));
    }

    private List<String> messages() {
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    private void assertSequence(String method, boolean failure) {
        List<String> logs = messages();
        assertEquals(5, logs.size(), () -> "Logs AOP pour " + method + " : " + logs);
        assertTrue(logs.stream().allMatch(s -> s.contains(method)));
        assertTrue(logs.get(0).contains("[AOP][AROUND][DEBUT]"));
        assertTrue(logs.get(1).contains("[AOP][BEFORE]"));
        assertTrue(logs.get(2).contains(failure ? "[AOP][AFTER_THROWING]" : "[AOP][AFTER_RETURNING]"));
        assertTrue(logs.get(3).contains("[AOP][AFTER]"));
        assertTrue(logs.get(4).matches(".*\\[AOP\\]\\[AROUND\\]\\[FIN\\].*dureeMs=\\d+"));
    }
}
