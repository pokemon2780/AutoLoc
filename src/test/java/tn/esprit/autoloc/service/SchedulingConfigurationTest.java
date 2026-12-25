package tn.esprit.autoloc.service;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.config.CronTask;
import org.springframework.scheduling.support.CronExpression;
import tn.esprit.autoloc.config.SchedulingConfig;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class SchedulingConfigurationTest {

    @Test
    void enregistreLesDeuxTachesAvecLesCronQuotidiens() {
        try (var context = context(true)) {
            var processor = context.getBean(ScheduledAnnotationBeanPostProcessor.class);
            Set<String> crons = processor.getScheduledTasks().stream()
                    .map(task -> task.getTask())
                    .filter(CronTask.class::isInstance)
                    .map(CronTask.class::cast)
                    .map(CronTask::getExpression)
                    .collect(Collectors.toSet());

            assertEquals(Set.of("0 0 7 * * *", "0 0 1 * * *"), crons);
            assertEquals(2, processor.getScheduledTasks().size());

            // Le 5 janvier 2030 est un samedi : les tâches tournent aussi le week-end.
            LocalDateTime samedi = LocalDateTime.of(2030, 1, 5, 0, 0);
            assertEquals(samedi.withHour(7), CronExpression.parse("0 0 7 * * *").next(samedi));
            assertEquals(samedi.withHour(1), CronExpression.parse("0 0 1 * * *").next(samedi));
            assertEquals(samedi.plusDays(1).withHour(7),
                    CronExpression.parse("0 0 7 * * *").next(samedi.withHour(7)));
        }
    }

    @Test
    void permetDeDesactiverLaPlanificationSansRetirerLesServices() {
        try (var context = context(false)) {
            assertTrue(context.getBeansOfType(ScheduledAnnotationBeanPostProcessor.class).isEmpty());
            assertNotNull(context.getBean(ContratSchedulerService.class));
            assertNotNull(context.getBean(VehiculeSchedulerService.class));
        }
    }

    private AnnotationConfigApplicationContext context(boolean enabled) {
        var context = new AnnotationConfigApplicationContext();
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "test", Map.of("autoloc.scheduling.enabled", Boolean.toString(enabled))));
        context.register(SchedulingConfig.class);
        context.registerBean(ContratSchedulerService.class,
                () -> new ContratSchedulerService(mock(IContratRepository.class)));
        context.registerBean(VehiculeSchedulerService.class,
                () -> new VehiculeSchedulerService(mock(IReservationRepository.class), mock(IVehiculeRepository.class)));
        context.refresh();
        return context;
    }
}
