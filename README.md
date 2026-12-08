# Application web de gestion de la scolarité universitaire

## Présentation

Application web destinée à centraliser les demandes et les services de scolarité d'une université.

## Espaces fonctionnels prévus

- Espace étudiant : demandes, suivi et réclamations.
- Espace administrateur : gestion des utilisateurs et des rôles.
- Gestion des relevés de notes.
- Gestion des attestations.
- Gestion des stages.

## Réinitialiser le mot de passe administrateur

Si le mot de passe administrateur est perdu, définissez temporairement `ADMIN_PASSWORD` avec un
nouveau mot de passe et `ADMIN_RESET_PASSWORD=true` dans les variables d'environnement de lancement.
`ADMIN_IDENTIFIANT` doit correspondre à l'identifiant du compte administrateur général. Démarrez
l'application une fois, puis remettez immédiatement `ADMIN_RESET_PASSWORD=false` et redémarrez-la.
Le nouveau mot de passe est enregistré sous forme hachée ; les autres comptes et données ne sont pas
modifiés. N'ajoutez pas le nouveau mot de passe à Git.

## Gestion des conventions de stage

Le gestionnaire du service « Convention de stage » accède à son tableau de bord sur
`/gestionnaire/stages/dashboard`, puis peut filtrer les demandes, consulter les informations du
stage, accepter ou refuser une demande et répondre aux réclamations du service.
L'acceptation génère un PDF dans `uploads/conventions` et l'envoie à l'étudiant par e-mail.
La demande doit contenir l'entreprise d'accueil, les dates de début et de fin ainsi que le sujet
du stage dans ses informations supplémentaires.

## Technologies

- Java 21
- Spring Boot
- Spring MVC et Thymeleaf
- HTML, CSS, Bootstrap et JavaScript
- MySQL
- Spring Data JPA / Hibernate
- Spring Security
- Maven
- Git et GitHub
- Jira

## Prérequis

- JDK 21
- Maven (ou le Maven Wrapper fourni)
- MySQL

## Préparer la base de données

Créer une base de données locale :

```sql
CREATE DATABASE gestion_scolarite
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

Les paramètres de connexion sont définis dans `src/main/resources/application.properties`.
Par défaut, l'application utilise `root` sans mot de passe. Adaptez les variables d'environnement
à votre installation ; ne mettez jamais un mot de passe personnel dans Git.

Exemple sous Windows PowerShell :

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="votre_mot_de_passe"
$env:DB_URL="jdbc:mysql://localhost:3306/gestion_scolarite"
```

## Lancer le projet

À la racine du projet :

```bash
./mvnw spring-boot:run
```

Sous Windows :

```bat
mvnw.cmd spring-boot:run
```

## Organisation du code

Le code Java est organisé par couches dans `ma.universite.gestion_scolarite` :

- `config` : configuration générale.
- `security` : authentification et autorisations.
- `controller` : contrôleurs web.
- `service` : logique métier.
- `repository` : accès aux données.
- `entity` : entités persistées.
- `dto` : objets de transfert de données.
- `exception` : gestion des erreurs.

Les pages Thymeleaf sont dans `src/main/resources/templates` et les ressources statiques dans
`src/main/resources/static`.

## Travail en équipe

Le projet est prévu pour une équipe de cinq membres. Les fonctionnalités, les responsabilités et
les tâches seront suivies dans Jira. Les contributions doivent être commitées avec le compte GitHub
personnel de chaque membre.
