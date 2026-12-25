package tn.esprit.autoloc.aspect;

import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Journalisation transversale des méthodes publiques de la couche service.
 * Aucune modification des arguments, des retours ou des exceptions métier.
 */
@Aspect
@Component
@Order(0)
@Slf4j
public class ServiceLoggingAspect {

    // Uniquement les méthodes publiques des beans @Service dans le package service.
    @Pointcut("execution(public * tn.esprit.autoloc.service..*(..))"
            + " && @within(org.springframework.stereotype.Service)")
    public void serviceMethods() {
        // Déclaration du pointcut commun.
    }

    @Before("serviceMethods()")
    public void logBefore(JoinPoint joinPoint) {
        log.info("[AOP][BEFORE] Appel de {}", methodName(joinPoint));
    }

    @AfterReturning("serviceMethods()")
    public void logAfterReturning(JoinPoint joinPoint) {
        // On ne journalise pas les DTO retournés ni les données personnelles.
        log.info("[AOP][AFTER_RETURNING] Succès de {}", methodName(joinPoint));
    }

    @AfterThrowing(pointcut = "serviceMethods()", throwing = "exception")
    public void logAfterThrowing(JoinPoint joinPoint, Throwable exception) {
        // Le type suffit pour identifier l'échec ; pas de message ou de contenu sensible.
        log.warn("[AOP][AFTER_THROWING] Échec de {} | exception={}",
                methodName(joinPoint), exception.getClass().getSimpleName());
    }

    @After("serviceMethods()")
    public void logAfter(JoinPoint joinPoint) {
        log.info("[AOP][AFTER] Sortie de {}", methodName(joinPoint));
    }

    @Around("serviceMethods()")
    public Object logDuration(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = methodName(joinPoint);
        long start = System.nanoTime();
        log.info("[AOP][AROUND][DEBUT] {}", method);
        try {
            // Appel unique de la méthode cible ; la valeur ou l'exception reste inchangée.
            return joinPoint.proceed();
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            log.info("[AOP][AROUND][FIN] {} | dureeMs={}", method, durationMs);
        }
    }

    private String methodName(JoinPoint joinPoint) {
        return joinPoint.getTarget().getClass().getSimpleName() + "." + joinPoint.getSignature().getName();
    }
}
