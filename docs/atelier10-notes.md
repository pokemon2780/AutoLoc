# Atelier 10 — Programmation orientée aspect (Spring AOP)

## 1. Configuration

Le projet conserve Spring Boot 4.2.1 et Java 17 comme cible de compilation.
Dans `pom.xml` on ajoute `spring-boot-starter-aspectj` (le starter AOP/AspectJ
disponible pour la version Spring Boot utilisée), qui fournit Spring AOP et AspectJ Weaver.

Classes ajoutées :

- [AopConfig.java](../src/main/java/tn/esprit/autoloc/config/AopConfig.java) : `@Configuration`
  et `@EnableAspectJAutoProxy(proxyTargetClass = true)`.
- [ServiceLoggingAspect.java](../src/main/java/tn/esprit/autoloc/aspect/ServiceLoggingAspect.java) :
  `@Aspect`, `@Component`, `@Slf4j` (SLF4J) et `@Order(0)`.
- [Atelier10AopTest.java](../src/test/java/tn/esprit/autoloc/Atelier10AopTest.java) :
  vérification des proxies, des logs et des résultats des services.

La configuration `application.properties` active les logs de l'aspect au niveau INFO.
L'aspect est exécuté sur les beans annotés `@Service`, notamment les services
des clients, véhicules, contrats, réservations, agences et les services planifiés.

## 2. Pointcut commun

```java
@Pointcut("execution(public * tn.esprit.autoloc.service..*(..))"
        + " && @within(org.springframework.stereotype.Service)")
public void serviceMethods() {
    // Déclaration du pointcut commun.
}
```

Ce pointcut cible les appels aux méthodes publiques des beans `@Service` dans
le package service et ses sous-packages. Il ne cible pas les contrôleurs ni
les repositories. Les méthodes privées et les appels internes d'une méthode
à une autre sur le même objet ne passent pas par le proxy Spring AOP.

## 3. Advice implémentés

| Advice | Moment | Rôle |
|---|---|---|
| `@Before` | Avant l'exécution | Journaliser le nom de la méthode. |
| `@Around` | Autour de l'exécution | Appeler proceed() une seule fois ; mesurer la durée dans finally, même si une exception survient. |
| `@AfterReturning` | Retour normal (y compris void) | Indiquer le succès sans journaliser le DTO. |
| `@AfterThrowing` | Exception | Journaliser le type de l'exception, sans empêcher sa propagation. |
| `@After` | À la sortie, dans les deux cas | Journaliser la fin de la méthode. |

Les marqueurs sont `[AOP][AROUND][DEBUT]`, `[AOP][BEFORE]`,
`[AOP][AFTER_RETURNING]` ou `[AOP][AFTER_THROWING]`, `[AOP][AFTER]` et
`[AOP][AROUND][FIN]` avec la durée en millisecondes (dureeMs).
La journalisation ne contient pas les arguments, les objets retournés, les
mots de passe ni les messages d'exception potentiellement sensibles.
Le résultat et les exceptions métier restent inchangés. L'aspect est ordonné
avant l'advice de transaction standard afin d'observer également les erreurs
provenant de la transaction. Aucune modification des entités, des repositories
ou de la structure de la base n'a été nécessaire.

## 4. Vérification automatisée

Dans le terminal IntelliJ sous Windows :

```powershell
.\mvnw.cmd clean test
```

Les huit tests de l'atelier 10 utilisent le contexte Spring, une base H2 isolée,
MockMvc et un appender Logback. Ils vérifient les cinq advice sur les méthodes
réelles, la conservation des codes HTTP et des exceptions, le retour d'une
création, le retour void, le périmètre service et l'absence de données
personnelles dans les messages.

Résultat vérifié sur H2 (JDK 21, compilation cible Java 17) :

```text
Tests run: 60, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Les 52 anciens tests et les huit nouveaux tests ont réussi.

Pour exécuter uniquement l'atelier :

```powershell
.\mvnw.cmd "-Dtest=Atelier10AopTest" test
```

## 5. Démonstration via Swagger ou Postman

Démarrer l'application avec :

```powershell
.\mvnw.cmd spring-boot:run
```

Ouvrir http://localhost:8080/api/swagger-ui.html ou Postman.
Exécuter ces deux requêtes de lecture (elles ne créent ni ne suppriment de données).

### Cas normal

`GET http://localhost:8080/api/clients`

HTTP 200. Dans la console IntelliJ, rechercher `[AOP]` :
AROUND/DEBUT, BEFORE, AFTER_RETURNING, AFTER, AROUND/FIN,
pour ClientServiceImpl.findAll.

### Cas d'échec volontaire

`GET http://localhost:8080/api/contrats/echeances?heures=0`

HTTP 400. Le paramètre 0 est bien transmis au service, qui lève une
IllegalArgumentException. Dans la console, AFTER_THROWING doit apparaître
à la place de AFTER_RETURNING. AFTER et AROUND/FIN s'exécutent également.

La requête invalide est intentionnelle pour démontrer @AfterThrowing ;
elle ne doit pas être confondue avec une régression.

### Preuves d'exécution ajoutées au dépôt

Ces images sont des rendus fidèles des lignes réelles produites par Maven et
capturées lors des tests d'intégration H2 (ce ne sont pas des captures d'IntelliJ
sur la base MySQL de l'utilisateur).

![Logs AOP : succès HTTP 200](captures/atelier10/01-aop-succes.png)

![Logs AOP : exception HTTP 400 attendue](captures/atelier10/02-aop-exception.png)

[Journal textuel original (extraits)](captures/atelier10/logs-aop-tests.txt).

### Captures locales à fournir si demandées

- Capture de la console avec les advice d'une exécution normale.
- Capture de la console avec les advice d'une exécution en erreur.
- Éventuellement capture du test Maven réussi.

Conserver les captures de l'exécution MySQL locale dans
`docs/captures/atelier10/`. Ne pas capturer de mots de passe ni de données
personnelles réelles.
