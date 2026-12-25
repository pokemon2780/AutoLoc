package tn.esprit.autoloc.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activation des tâches planifiées, désactivables pendant les tests. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "autoloc.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
