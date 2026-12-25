# Atelier 9 — Requêtes Spring Data JPA (keyword) et JPQL

## 1. Requêtes et endpoints

Les repositories réalisent la sélection et l'agrégation en base. Les cinq services
existants contrôlent leurs paramètres et transforment les entités en DTO,
ou retournent directement les projections DTO. Les contrôleurs exposent
uniquement les services et documentent les endpoints via SpringDoc.
Les sept endpoints sont en GET (lectures transactionnelles) ; les anciennes
opérations CRUD et affectations restent inchangées.

| Type | Repository | Méthode | Endpoint (préfixe /api) |
|---|---|---|---|
| Keyword | IContratRepository | findAllByReservation_Client_NomIgnoreCaseAndReservation_Client_PrenomIgnoreCaseOrderByIdContratAsc | GET /contrats/par-client?nom=...&prenom=... |
| Keyword | IReservationRepository | findAllByClient_IdClientAndVehicule_IdVehiculeAndDateFinBetweenOrderByDateFinDescIdReservationDesc | GET /reservations/recherche?idClient=...&idVehicule=...&dateDebut=...&dateFin=... |
| Keyword | IAgenceRepository | findDistinctByVehicules_Reservations_Contrat_MontantTotalGreaterThan | GET /agences/contrats-superieurs?montant=500 |
| JPQL | IVehiculeRepository | rechercherVehiculesDisponibles | GET /vehicules/disponibles?ville=Tunis&categorie=CITADINE&dateDebut=...&dateFin=... |
| JPQL | IAgenceRepository | calculerChiffreAffairesParAgence | GET /agences/chiffre-affaires |
| JPQL | IContratRepository | findContratsArrivantAEcheance (réutilisée depuis l'atelier 8) | GET /contrats/echeances?heures=48 |
| JPQL | IClientRepository | classerClientsParNombreReservations (PageRequest.of(0, 5)) | GET /clients/top5 |

### Règles métier retenues

- Le nom et le prénom sont insensibles à la casse. Tous les contrats de tous les clients
  correspondant aux critères sont retournés, y compris les homonymes.
- Les deux dates de recherche des réservations encadrent **dateFin** (bornes incluses).
  Le tri est dateFin décroissant puis idReservation décroissant.
- Une agence est sélectionnée si **au moins un** contrat dépasse strictement le seuil.
  Le lien traverse agence -> véhicules -> réservations -> contrat. DISTINCT évite les doublons.
- Disponibilité : le véhicule a le statut DISPONIBLE et appartient à une agence dans la ville
  donnée (insensible à la casse). La catégorie doit correspondre. Une réservation CONFIRMEE
  ou EN_ATTENTE chevauche la période si r.dateDebut <= dateFin et r.dateFin >= dateDebut
  (bornes incluses, y compris le jour de retour). Les réservations ANNULEE et TERMINEE
  ne bloquent pas la disponibilité. La recherche reste conservatrice : les véhicules LOUE
  ou MAINTENANCE sont exclus, même lorsque la période recherchée est future.
- Chiffre d'affaires : somme des montants de tous les contrats rattachés à chaque agence.
  L'énoncé ne demande ni filtre de validité ni calcul des paiements encaissés.
  Les agences sans contrat retournent 0 ; les contrats sans agence liée sont exclus.
- Échéances sous N heures : contrats valides associés à une réservation CONFIRMEE.
  La période va de la date du jour à la date obtenue par maintenant.plusHours(N), incluses,
  dans le fuseau Africa/Tunis. **La précision est journalière** (LocalDate et non LocalDateTime) :
  une échéance exacte à l'heure près demanderait une heure de fin dans le modèle de données.
  N doit être strictement positif. N=48 reste compatible avec l'atelier 8.
- Classement : nombre de réservations, tous statuts confondus. Les clients sans réservation
  ont un compte de zéro ; en cas d'égalité, l'identifiant croissant départage. PageRequest
  limite à cinq résultats dans la requête SQL, pas après chargement de tous les clients.
- Les recherches sans résultat renvoient HTTP 200 et une liste vide. Les paramètres invalides
  (dates inversées, identifiant non positif, montant négatif, heures non positives, texte
  vide ou catégorie invalide) provoquent HTTP 400.

Aucune migration de base de données, nouvelle table ou dépendance.

## 2. Projections

- ChiffreAffairesAgenceDTO : idAgence, nomAgence, chiffreAffaires.
- ClientClassementDTO : idClient, nom, prenom, nombreReservations.
- ContratEcheanceDTO (atelier 8) : idContrat, idReservation, dateEcheance.

## 3. Vérification automatisée

Depuis le répertoire du projet, sous PowerShell :

```powershell
.\mvnw.cmd clean test
```

Atelier9RequetesTest exécute les sept endpoints avec MockMvc et une base H2 isolée,
avec planification désactivée, et vérifie également les paramètres invalides.

Résultat vérifié (compilation cible Java 17, JDK 21 et H2) :

```text
Tests run: 52, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Les 44 tests précédents et les 8 nouveaux tests ont réussi. La collection Postman
est également vérifiée ci-dessous sur H2 ; les captures de la démonstration MySQL
locale restent à réaliser.

## 4. Démonstration avec Postman

### Résultat réel avec Newman (Postman CLI)

La collection complète a été exécutée contre l'application Spring Boot démarrée
avec une base H2 isolée et la planification désactivée :

| Mesure | Exécuté | Échecs |
|---|---:|---:|
| Requêtes HTTP | 12 | 0 |
| Scripts de test | 12 | 0 |
| Assertions | 36 | 0 |

Les cinq POST ont retourné HTTP 201 et les sept GET HTTP 200. Toutes les
assertions de la collection sont passées, notamment l'exclusion du véhicule
réservé, le chiffre d'affaires de 750 et le classement décroissant.

### Reproduire sur MySQL local

1. Utiliser uniquement la base locale de développement. Démarrer l'application :

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

2. Importer `postman/AutoLoc-Atelier9.postman_collection.json`.
   La variable baseUrl vaut http://localhost:8080 ; le préfixe /api figure dans les requêtes.
3. Exécuter **Run collection** dans l'ordre : préparation, keyword, JPQL.
   Le dossier de préparation crée une agence, un client, deux véhicules DISPONIBLE et une
   réservation confirmée avec contrat valide de 750 qui expire demain.
   Les identifiants et les dates du jour sont automatiquement renseignés.
   Chaque exécution crée de nouvelles données de test, sans effacer les précédentes.
4. Vérifier HTTP 200 et les tests des sept requêtes GET. Avec les données préparées :
   - K1 : le contrat du client est retourné.
   - K2 : la réservation est retournée (tri vérifié).
   - K3 : l'agence est retournée pour montant=500, une seule fois.
   - J1 : le véhicule libre apparaît ; celui réservé est absent.
   - J2 : le CA de la nouvelle agence vaut 750.
   - J3 : le contrat créé apparaît pour heures=48.
   - J4 : au maximum cinq clients, nombreReservations décroissant.

## 5. Démonstration avec Swagger

Ouvrir http://localhost:8080/api/swagger-ui.html.
Les sept endpoints sont classés sous Contrats, Reservations, Agences, Vehicules et Clients.
Utiliser les données de test préparées avec Postman ou les créer avec Swagger :

- POST /agences : `{"nom":"Agence test atelier9","ville":"Tunis"}`.
- POST /clients : `{"nom":"TestAtelier9","prenom":"Ahmed","email":"atelier9@example.com"}`.
- POST /vehicules : créer deux véhicules CITADINE et DISPONIBLE, liés à l'agence
  par idAgence, chacun avec une immatriculation unique, une marque, un modèle et
  un tarif journalier. Noter les identifiants.
- POST /reservations/avec-contrat : renseigner idClient, idVehicule (le premier véhicule),
  dateDebut (aujourd'hui), dateFin (demain), statut CONFIRMEE, dateSignature
  (aujourd'hui), montantTotal 750, valide true.
- Pour chaque GET de la section 1, cliquer sur Try it out, renseigner les
  critères correspondants et cliquer Execute. Le second véhicule doit apparaître
  dans la recherche des disponibilités, pas le premier.
- Pour /contrats/echeances, tester N=24 puis N=48, en adaptant les réservations.
- Pour /clients/top5, ajouter d'autres clients/réservations si nécessaire pour
  observer la limite de cinq résultats et l'ordre décroissant.

## 6. Captures de validation à conserver

Créer le dossier `docs/captures/atelier9/` et y ajouter les captures réelles de
l'exécution locale (champs de recherche et réponse HTTP/JSON visibles) :

- keyword-1-contrats-client.png
- keyword-2-reservations.png
- keyword-3-agences.png
- jpql-1-disponibilites.png
- jpql-2-chiffre-affaires.png
- jpql-3-echeances.png
- jpql-4-top5.png
- tests-build-success.png

Ne pas inclure de secrets ni de données personnelles réelles dans les captures.
