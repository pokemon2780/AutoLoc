# Atelier 7 — Services d'affectation JPA

Les cinq signatures de l'énoncé sont respectées dans les interfaces
`IReservationService`, `IVehiculeService` et `IContratService`.
Les implémentations portent `@Transactional` : recherche, validation,
association JPA, sauvegarde et conversion en DTO restent dans la couche service.
Les contrôleurs exposent uniquement les méthodes et délèguent aux services.

## Les cinq opérations

| Signature (service) | Endpoint (préfixe /api) | Propriétaire JPA |
|---|---|---|
| `ReservationResponseDTO affecterReservationAClient(Long idReservation, String nom, String prenom)` | PUT /reservations/{idReservation}/affecter-client?nom=…&prenom=… | Reservation.client |
| `VehiculeDTO affecterVehiculeAEquipement(Long idVehicule, Long idEquipement)` | PUT /vehicules/{idVehicule}/equipements/{idEquipement} | Vehicule.equipements, table vehicule_equipement |
| `VehiculeDTO affecterMaintenanceAvehicule(String description, String immatriculation)` | PUT /vehicules/affecter-maintenance?description=…&immatriculation=… | Maintenance.vehicule |
| `ContratDTO affecterContratAReservation(LocalDate dateSignature, LocalDate dateDebut, LocalDate dateFin)` | PUT /contrats/affecter-reservation?dateSignature=…&dateDebut=…&dateFin=… | Contrat.reservation (OneToOne) |
| `ReservationResponseDTO creerReservationEtContratAssocie(ReservationWithContratRequestDTO requestDTO)` | POST /reservations/avec-contrat | Reservation.client, Reservation.vehicule et Contrat.reservation |

Les corps de réponse ne contiennent pas d'entités. ReservationResponseDTO
contient l'identifiant, les dates, le statut et les IDs client, véhicule, contrat.
VehiculeDTO expose en plus les listes `idsEquipements` et `idsMaintenances`
en lecture seule. Les routes CRUD de l'atelier 6 sont conservées.

## Règles retenues pour les cas non précisés

- Les noms, descriptions et immatriculations sont recherchés sans distinction
  de casse ; les dates sont des dates ISO exactes (AAAA-MM-JJ).
- Une absence donne 404 ; plusieurs correspondances donnent 409. On ne choisit
  jamais une ligne arbitraire.
- Les affectations client et maintenance peuvent modifier un lien existant ;
  les deux côtés sont synchronisés. Une affectation d'équipement répétée
  ne duplique pas la ligne de jointure.
- La relation contrat-réservation reste unique. Répéter le même lien est accepté ;
  un contrat ou une réservation déjà lié à une autre entité donne 409.
- La création combinée reçoit des références vers un client et un véhicule
  existants, la période, le statut et les champs du contrat. Le montant est
  fourni par l'appelant, car l'énoncé ne définit pas de règle de calcul.
  Les deux insertions sont atomiques : si le contrat échoue, la réservation
  est annulée par rollback.
- Les contrôles de saisie des DTO et le gestionnaire central des erreurs de
  l'atelier 6 sont conservés ; les erreurs 409 d'ambiguïté ont un message dédié.

### Exemple de création combinée

```json
{
  "dateDebut": "2030-01-10",
  "dateFin": "2030-01-14",
  "statut": "CONFIRMEE",
  "idClient": 1,
  "idVehicule": 1,
  "dateSignature": "2030-01-09",
  "montantTotal": 450,
  "valide": true
}
```

Remplacer les identifiants d'exemple par ceux de la base. La réponse 201
contient notamment `idReservation` et `idContrat`, générés par JPA.

## Exécution et validation

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Swagger : http://localhost:8080/api/swagger-ui.html

Importer `postman/AutoLoc-Atelier7.postman_collection.json` dans Postman.
Sélectionner l'environnement local ou la variable baseUrl de la collection.
Exécuter Préparation, Les cinq services, Vérifications, puis le nettoyage
optionnel après avoir pris les captures d'écran. Les identifiants de test sont
capturés automatiquement ; aucune suppression n'utilise un ID métier fixe.
Les tests d'intégration sont exécutés sur H2, pas sur la base MySQL locale.

### Résultat vérifié

Compilation cible Java 17, JDK 21 et base de test H2 :

```text
Tests run: 35, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Les 26 tests de l'atelier 6 sont toujours réussis. Les 9 tests d'intégration
ajoutés vérifient les cinq opérations, la persistance des associations, les
recherches ambiguës, l'absence de doublons dans la table de jointure et le
rollback de la création combinée après un échec du contrat.

### Captures à réaliser

- Les cinq appels avec leurs réponses DTO (quatre 200, un 201).
- Les GET de vérification des associations, dont le contrat créé avec la réservation.
- Un exemple d'erreur 400/404 et le résultat des tests Maven.
