# Atelier 8 — Scheduling et tâches planifiées

## Activation et horaires

Le package `config` contient `SchedulingConfig` avec `@EnableScheduling`.
Les services sont des beans Spring `@Service`, munis de méthodes `@Scheduled`.

| Service | Méthode planifiée | Cron (secondes, minutes, heures, jour, mois, jour de semaine) | Exécution |
|---|---|---|---|
| ContratSchedulerService | identifierContratsArrivantAEcheance() | `0 0 7 * * *` | Chaque jour à 07h00 |
| VehiculeSchedulerService | cloturerLocationsTerminees() | `0 0 1 * * *` | Chaque jour à 01h00 |

Le fuseau utilisé par les deux tâches est `Africa/Tunis`. Samedi et dimanche sont
inclus. Les propriétés de configuration sont dans application.properties :

```properties
autoloc.scheduling.enabled=true
autoloc.scheduling.contrats.cron=0 0 7 * * *
autoloc.scheduling.vehicules.cron=0 0 1 * * *
```

L'application doit être démarrée pour exécuter ces tâches. Aucune nouvelle
dépendance, colonne ou table n'est nécessaire. Il n'est pas nécessaire d'appeler
un endpoint REST pour déclencher les opérations.

## 1. Contrats arrivant à échéance sous 48 heures

Contrat ne possède pas de date de fin : l'échéance retenue est
`Contrat.reservation.dateFin`. Les dates étant des LocalDate (sans heure),
la fenêtre est J à J+2 incluses, en jours calendaires tunisiens.
La recherche porte sur les contrats valides liés à une réservation CONFIRMEE ;
elle exclut les contrats expirés, non valides, sans réservation et les réservations
ANNULEE, EN_ATTENTE ou TERMINEE.

La méthode du repository `findContratsArrivantAEcheance` utilise une projection
JPQL `ContratEcheanceDTO` et renvoie seulement l'ID du contrat, l'ID de la
réservation et la date d'échéance. Le scheduler affiche le nombre et les IDs
dans les logs via SLF4J. Il ne modifie ni n'envoie les contrats, car l'énoncé
demande uniquement de les identifier.

## 2. Clôture automatique des locations

Une fin de réservation est traitée comme la date du retour prévue, sans heure.
À 01h00, le service clôture les réservations CONFIRMEE dont
`dateFin <= dateReference` : le statut devient TERMINEE. Le choix <=
inclut les locations en retard après un arrêt de l'application. Une réservation
confirmée sans véhicule est clôturée sans provoquer d'erreur.

Les véhicules concernés et précédemment LOUE passent à DISPONIBLE,
sauf si une autre réservation CONFIRMEE est encore en cours pour le même
véhicule (dateDebut <= J et dateFin > J). Les véhicules MAINTENANCE restent
inchangés ; une réservation future ne bloque pas la disponibilité actuelle.
Une réservation annulée, en attente ou déjà terminée n'est pas modifiée.
Un véhicule est compté au plus une fois par exécution.

La clôture se déroule dans une transaction JPA. Une exécution répétée
le même jour ne clôture pas deux fois les mêmes locations.
`ClotureLocationsDTO` contient le bilan des réservations terminées et
des véhicules remis à disposition.

## 3. Tester sans attendre 01h00 ou 07h00

**Utiliser uniquement une base locale de développement ou de test** :
la clôture est une véritable opération d'écriture, pas une simulation.

Lancer les tests automatisés :

```powershell
.\mvnw.cmd clean test
```

La planification réelle est désactivée dans les contextes H2 des tests
d'intégration pour que les données de test ne soient pas modifiées par
l'heure du système. Les tests invoquent les services avec une date de
référence déterminée et contrôlent notamment les changements enregistrés.
Un test de configuration vérifie aussi l'enregistrement des deux CronTask.

### Résultat des tests

Compilation cible Java 17, exécution sous JDK 21 et H2 :

```text
Tests run: 44, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Les 35 tests des ateliers précédents et les 9 nouveaux tests ont réussi.
Les tests confirment les deux expressions cron, les bornes de la fenêtre
d'échéance, la clôture des locations, l'idempotence et la protection des
véhicules en maintenance ou encore loués.

### Démonstration en classe

1. Démarrer l'application, ouvrir Swagger : http://localhost:8080/api/swagger-ui.html.
2. Pour le contrat, créer une réservation CONFIRMEE avec dateFin demain
   (ou après-demain) et un contrat valide avec son idReservation. Pour la
   clôture, créer un véhicule LOUE de test et une réservation CONFIRMEE
   avec dateFin aujourd'hui ou hier, en renseignant son idVehicule.
3. Arrêter Spring Boot (Ctrl+C). Dans application.properties, modifier
   **uniquement le cron du service à démontrer**, par exemple
   `autoloc.scheduling.contrats.cron=0/15 * * * * *` (toutes les 15 secondes).
   Pour la clôture, utiliser `autoloc.scheduling.vehicules.cron=0/15 * * * * *`
   sur la base de test. Laisser l'autre tâche sur son horaire normal.
4. Relancer avec `.\mvnw.cmd spring-boot:run` et observer les messages
   du scheduler dans le terminal.
5. Pour la clôture, vérifier via GET /reservations/{id} que le statut est
   TERMINEE, et via GET /vehicules/{id} que le véhicule est DISPONIBLE.
6. Arrêter le serveur, remettre les expressions originales
   `0 0 7 * * *` et `0 0 1 * * *`, puis relancer normalement.
   Ne pas commiter les crons accélérés de démonstration.

Il n'y a pas de nouvel endpoint pour les tâches planifiées : Swagger sert
à préparer et consulter les données, tandis que les logs montrent leur
exécution automatique.
