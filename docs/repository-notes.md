# Atelier 3 — Spring Data JPA

## Note technique : Repository et qualité du code

### 1. Choix des interfaces Repository

Dans le projet AutoLoc, l'interface `JpaRepository` a été
retenue pour les neuf entités JPA.

Elle fournit les opérations CRUD, le tri, la pagination
et des fonctionnalités complémentaires comme
`saveAndFlush()` et `flush()`.

| Interface Repository | Interface étendue | Justification |
|---|---|---|
| IAgenceRepository | `JpaRepository<Agence, Long>` | Gestion CRUD des agences, recherche et pagination. |
| IClientRepository | `JpaRepository<Client, Long>` | Création, consultation, modification et suppression des clients. |
| IContratRepository | `JpaRepository<Contrat, Long>` | Gestion des contrats, CRUD complet et utilisation de saveAndFlush(). |
| IEmployeRepository | `JpaRepository<Employe, Long>` | Gestion des employés et recherche par identifiant. |
| IEquipementRepository | `JpaRepository<Equipement, Long>` | Gestion et consultation des équipements. |
| IMaintenanceRepository | `JpaRepository<Maintenance, Long>` | Enregistrement et suivi des maintenances. |
| IPaiementRepository | `JpaRepository<Paiement, Long>` | Consultation des paiements associés aux contrats. |
| IReservationRepository | `JpaRepository<Reservation, Long>` | Gestion des réservations et consultation des données. |
| IVehiculeRepository | `JpaRepository<Vehicule, Long>` | Gestion CRUD des véhicules, tri et pagination. |

**Justification générale :**

Le choix de `JpaRepository` permet de réduire le code
répétitif et de simplifier la couche de persistance.
Spring Data JPA génère automatiquement les implémentations
des interfaces Repository.

### 2. Vérification des repositories

Lors du démarrage de l'application Spring Boot,
les neuf interfaces Repository sont détectées
automatiquement par Spring Data JPA.

Le journal de démarrage affiche :

    Found 9 JPA repository interfaces.

Ce résultat confirme la détection des neuf repositories
par le framework.

### 3. Couche service

La couche service assure la séparation entre les
contrôleurs REST et la couche de persistance.

Les repositories sont injectés par constructeur.

Toutes les entités disposent des méthodes de consultation
`findAll()` et `findById()`.

Les opérations CRUD sont exposées pour les agences,
les clients, les contrats, les employés, les équipements,
les maintenances, les réservations et les véhicules.

Les lectures utilisent `@Transactional(readOnly = true)`
et les écritures utilisent `@Transactional`.

La modification charge l'entité existante afin de
conserver son identifiant et de maîtriser la mise à jour
de ses associations.

Les suppressions restent soumises aux contraintes
d'intégrité référentielle de MySQL.

Le service Paiement expose uniquement les opérations
de consultation. La création et la suppression des
paiements sont pilotées par le service Contrat.

#### Exemple Contrat–Paiement : cascade et orphanRemoval

La relation `Contrat.paiements` utilise :

    @OneToMany(
        mappedBy = "contrat",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )

Les méthodes `ajouterPaiement` et `retirerPaiement`
synchronisent les deux côtés de l'association.
`Paiement.contrat` représente le côté propriétaire.

| Opération | Appel | Comportement JPA attendu |
|---|---|---|
| Création du contrat et du paiement | `contrat.ajouterPaiement(paiement)` puis `contratRepository.save(contrat)` | Enregistrement du paiement avec le contrat (PERSIST). |
| Lecture | `contratRepository.findById(id)` puis `getPaiements()` en transaction | Consultation des paiements rattachés au contrat. |
| Mise à jour du contrat | `contratService.update(id, valeurs)` | Modification des attributs simples sans écraser les paiements. |
| Suppression d'un paiement | `contratService.removePaiement(idContrat, idPaiement)` | Suppression du paiement grâce à orphanRemoval. |
| Suppression d'un contrat | Suppression du contrat via le service | Suppression des paiements associés grâce à la cascade REMOVE. |

### 4. Analyse SonarQube — Détection et correction des anomalies

L'analyse statique du projet avec SonarQube for IDE
permet d'identifier les anomalies de qualité du code
et d'améliorer sa lisibilité, sa maintenabilité
et sa fiabilité.

#### 4.1. Tableau des corrections

| Fichier concerné | Règle SonarQube | Anomalie | Correction | Résultat attendu |
|---|---|---|---|---|
| ClientService.java | java:S112 | Utilisation d'une exception générique RuntimeException. | Utilisation d'une exception plus spécifique. | Gestion plus précise des exceptions. |
| ClientService.java | java:S1128 | Présence d'un import inutilisé. | Suppression de l'import inutilisé. | Amélioration de la lisibilité du code. |
| ContratService.java | java:S106 | Utilisation de System.out.println(). | Utilisation d'un système de journalisation Logger. | Journalisation adaptée à Spring Boot. |
| Contrôleurs REST | java:S1710 | Utilisation redondante du conteneur @ApiResponses. | Utilisation directe des annotations répétables @ApiResponse. | Simplification des annotations Swagger. |
| Contrôleurs REST | java:S1128 | Import ApiResponses devenu inutile. | Suppression de l'import dans les neuf contrôleurs concernés. | Suppression des imports inutiles. |

Les trois premières corrections correspondent aux
corrections précédemment documentées dans le projet.

#### 4.2. Correction des annotations Swagger

SonarQube a signalé l'utilisation redondante
du conteneur `@ApiResponses`.

Avant correction :

    @ApiResponses({
        @ApiResponse(responseCode = "200",
                     description = "Client trouvé"),
        @ApiResponse(responseCode = "404",
                     description = "Client introuvable")
    })

Après correction :

    @ApiResponse(responseCode = "200",
                 description = "Client trouvé")
    @ApiResponse(responseCode = "404",
                 description = "Client introuvable")

L'annotation `@ApiResponse` étant répétable,
le conteneur `@ApiResponses` n'est pas nécessaire.

Cette correction simplifie le code sans modifier
la logique métier ni les réponses HTTP documentées.

#### 4.3. Bilan des corrections Swagger

| Fichier | Conteneurs supprimés |
|---|---:|
| AgenceController.java | 4 |
| ClientController.java | 4 |
| ContratController.java | 4 |
| EmployeController.java | 4 |
| EquipementController.java | 4 |
| MaintenanceController.java | 4 |
| ReservationController.java | 4 |
| VehiculeController.java | 4 |
| PaiementController.java | 1 |
| **Total** | **33** |

Les neuf imports `ApiResponses` devenus inutiles
ont également été supprimés.

Les fichiers `OpenApiConfig.java` et
`ApiExceptionHandler.java` ne nécessitent aucune
modification concernant cette règle.

### 5. Anomalie restante et amélioration future

| Règle SonarQube | Anomalie | Solution envisagée | Statut |
|---|---|---|---|
| java:S4684 | Utilisation directe des entités JPA dans les paramètres @RequestBody. | Introduction de DTO pour les requêtes REST. | À traiter ultérieurement. |

L'utilisation de DTO permettrait de mieux contrôler
les données reçues par l'API et de réduire le couplage
entre la couche REST et la couche de persistance.

Cette amélioration n'a pas été réalisée dans cet atelier
afin de conserver les interfaces existantes.

### 6. Conclusion

L'utilisation de Spring Data JPA a permis de simplifier
la couche de persistance grâce aux neuf interfaces
JpaRepository.

L'analyse SonarQube a permis d'identifier et de traiter
plusieurs problèmes de qualité du code, notamment
les annotations redondantes et les imports inutiles.

La migration vers les DTO constitue une perspective
d'amélioration de la sécurité et de la maintenabilité
de l'application AutoLoc.