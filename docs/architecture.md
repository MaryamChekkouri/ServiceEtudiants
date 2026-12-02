# Architecture du projet

L'application suit une architecture monolithique organisée en couches.

- **Controller** : reçoit les requêtes HTTP et sélectionne les vues.
- **Service** : contient la logique métier.
- **Repository** : assure l'accès aux données avec Spring Data JPA.
- **Entity** : représente les données persistées.
- **DTO** : transporte les données entre les couches lorsque nécessaire.
- **Security** : regroupe la configuration d'authentification et d'autorisation.
- **Templates** : contient les vues Thymeleaf.
- **Static** : contient les fichiers CSS, JavaScript et les images.

La base de données de développement est MySQL. Les paramètres de connexion sont configurables par
variables d'environnement afin que chaque membre de l'équipe puisse utiliser ses propres identifiants.
