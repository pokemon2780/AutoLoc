# Atelier 6 — DTO, validation et gestion centralisée des erreurs

## Architecture

Les neuf entités JPA, leurs relations et leurs repositories restent inchangés.
Les neuf DTO se trouvent dans `dto`, les neuf mappers manuels dans `mapper`.
Les contrôleurs échangent uniquement des DTO avec les services, qui convertissent
les entités en DTO à l'intérieur des transactions. Les routes de l'atelier 5
et leurs annotations SpringDoc sont conservées.

Les associations sont représentées par les identifiants `idAgence`, `idClient`,
`idVehicule`, `idReservation` et `idContrat`, sans sérialiser les graphes JPA.
Un contrat contient une liste de `PaiementDTO` ; chaque paiement référence son
contrat par son identifiant. Les paiements restent en lecture seule sur /paiements.
La création et la suppression des paiements passent, comme auparavant, par le
service des contrats. Le PUT d'un contrat conserve ses paiements. Les deux côtés
de l'association Contrat–Réservation sont synchronisés, notamment avant la suppression du contrat.
Un identifiant d'association omis ou nul en PUT conserve le lien existant ;
un identifiant fourni doit désigner une entité existante.

## Validation et erreurs

Le starter validation figure déjà dans le pom.xml. Les DTO contiennent des
contraintes Jakarta Validation (`@NotBlank`, `@NotNull`, `@Email`, `@Size`,
`@Positive`, `@PositiveOrZero`, `@Digits`, `@PastOrPresent`, `@AssertTrue`).
Les contrôleurs valident chaque corps POST/PUT avec `@Valid`. Les règles
métier existantes (montants, périodes, identifiants) sont conservées.
`ApiExceptionHandler` centralise les réponses structurées :

- 400 : données invalides, JSON illisible, paramètre invalide ;
- 404 : ressource introuvable ;
- 409 : violation des contraintes d'intégrité.

Exemple de corps d'erreur 400 :

```json
{
  "statut": 400,
  "message": "Erreur de validation des données",
  "horodatage": "2026-12-25T01:00:00",
  "erreurs": {
    "email": "doit être une adresse électronique bien formée"
  }
}
```

Le texte exact des messages de validation dépend de la locale.

## Exécution

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

L'application utilise la variable d'environnement MYSQL_PASSWORD pour MySQL.
Le test contextLoads et le test d'intégration HTTP utilisent H2 en mémoire pour ne pas dépendre de MySQL. Mockito utilise le mock maker subclass dans les tests (les dépendances simulées sont des interfaces), sans dépendre d'un attachement dynamique d'agent.

Swagger : http://localhost:8080/api/swagger-ui.html

Postman : importer `postman/AutoLoc-Atelier6.postman_collection.json`, sélectionner
l'environnement local ou laisser la variable baseUrl à http://localhost:8080.
Lancer les groupes dans l'ordre de la collection, puis le nettoyage, uniquement
sur une base de développement.

## Résultat des tests automatisés

Compilation cible Java 17, exécution sous JDK 21 et H2 :

```text
Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Le test d'intégration MockMvc vérifie les neuf ressources, les liens par ID,
la conservation des paiements au PUT et leur suppression en cascade. La collection
Postman et les captures sur MySQL local restent à exécuter.

## Captures à réaliser après exécution réelle

- GET d'un véhicule : DTO et idAgence, sans collections JPA ;
- POST d'un client valide : 201 ;
- POST d'un client invalide : 400 et erreurs par champ ;
- GET d'un identifiant absent : 404 ;
- création d'un contrat : paiements DTO et identifiants ;
- résultat du Collection Runner et écran Swagger.
