<div align="center">

# Bank Account · CQRS & Event Sourcing

**De la commande bancaire au relevé en temps réel : une application complète avec Spring Boot et Axon.**

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3.5.8](https://img.shields.io/badge/Spring_Boot-3.5.8-6DB33F?logo=springboot&logoColor=white)
![Axon 4.12.2](https://img.shields.io/badge/Axon-4.12.2-533E85)
![PostgreSQL 17.6](https://img.shields.io/badge/PostgreSQL-17.6-4169E1?logo=postgresql&logoColor=white)
![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![Tests vérifiés](https://img.shields.io/badge/Tests_vérifiés-20_%2B_9-success)

**ENSET · S9 · Microservices · Activité pratique n°4**

[Démarrer](#démarrage) · [Captures](#interface-et-captures) · [Architecture](#architecture) · [API](#api) · [Tests](#vérification)

</div>

Cette application de gestion de comptes bancaires met en pratique **CQRS** et **Event Sourcing** : les commandes valident les règles métier, les événements constituent l'historique de référence et une projection PostgreSQL fournit les lectures. Les opérations arrivent dans l'interface par **Server-Sent Events**.

![Navigation claire, actions bleues et relevé bancaire signé](docs/screenshots/02-desktop-overview.jpg)

## Interface et captures

La navigation relie les sections **Open account**, **Accounts**, **Overview** et **Statement**. Les deux dernières deviennent disponibles après sélection d’un compte. Les surfaces sont neutres, les actions et la sélection utilisent le bleu, et le vert reste réservé aux crédits et aux statuts actifs.

Le relevé affiche les montants signés, les soldes alignés et les numéros de séquence réels. Sur téléphone, toutes les colonnes restent accessibles par défilement horizontal. Le clavier, les libellés de formulaire, les messages d’erreur annoncés et les contrastes de texte ont été vérifiés.

| Relevé sur ordinateur | Contrôles sur téléphone |
| --- | --- |
| [![Relevé avec historique persistant](docs/screenshots/03-desktop-statement.jpg)](docs/screenshots/03-desktop-statement.jpg) | [![Solde et opérations sur téléphone](docs/screenshots/07-mobile-controls.jpg)](docs/screenshots/07-mobile-controls.jpg) |

**[Voir les 14 captures avant/après, les états du compte et les vues responsive](docs/SCREENSHOTS.md)** · [Audit et choix de design](docs/DESIGN.md)

Ces captures proviennent de l’application en cours d’exécution avec des données de démonstration ; ce sont des vues réelles, pas des maquettes.

## Fonctionnalités

| Fonctionnalité | Comportement |
| --- | --- |
| Création de compte | Solde initial, devise ISO 4217 et activation automatique |
| Crédit et débit | Validation des montants, du statut et du solde disponible |
| Gestion du statut | Suspension et réactivation ; écritures refusées sur un compte suspendu |
| Relevé bancaire | Historique ordonné des opérations et solde après chaque mouvement |
| Suivi en direct | Historique initial puis nouvelles opérations via SSE |
| Navigation de la page | Liens vers les sections existantes, avec état courant et disponibilité liée au compte sélectionné |
| Exploration des API | Swagger UI et document OpenAPI |
| Stack locale | Application, PostgreSQL, PgAdmin et Axon Server via Docker Compose |
| Vérification | 20 tests automatisés, 9 contrôles HTTP/SSE et vérifications de persistance |

**Exemple réellement vérifié :** `1 000,00 MAD + 250,50 MAD − 125,25 MAD = 1 125,25 MAD`.

## Démarrage

Prérequis : **JDK 21**, Maven 3.6.3+ et Docker avec Docker Compose. Aucun compte cloud n'est nécessaire.

```bash
git clone https://github.com/AyoubElho/bank-account-cqrs.git
cd bank-account-cqrs
mvn clean package
docker compose up -d --build
```

Docker Compose attend que PostgreSQL et Axon Server soient sains avant de démarrer l'application. Le premier lancement peut prendre quelques minutes. Ouvrir ensuite **[l'interface bancaire](http://127.0.0.1:8080)**, créer un compte et effectuer une première opération. Si `localhost` pointe vers un autre service sur votre machine, utiliser explicitement `127.0.0.1`.

| Service | Adresse |
| --- | --- |
| Interface bancaire | http://127.0.0.1:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Document OpenAPI | http://localhost:8080/v3/api-docs |
| Santé | http://localhost:8080/actuator/health |
| Console Axon Server | http://localhost:8024 |
| PgAdmin | http://localhost:5050 |

PgAdmin : `admin@example.com` / `admin_local_demo`. Ajouter un serveur avec hôte `postgres`, port `5432`, base `bank`, utilisateur `bank`, mot de passe `bank_local_demo`. Depuis la machine hôte, PostgreSQL est accessible sur le port **5433**.

Ce sont des identifiants de démonstration locale. Les ports Docker sont liés à `127.0.0.1`. Les mots de passe peuvent être remplacés via `POSTGRES_PASSWORD` et `PGADMIN_PASSWORD` dans un fichier `.env` non versionné.

```bash
docker compose ps
docker compose logs --tail=100 app
docker compose stop
# Redémarrage sans perte des données :
docker compose start
```

Les volumes nommés conservent les données PostgreSQL et les événements Axon. `docker compose down` conserve également les volumes ; l'option `-v` les supprime et efface les données.

> **Données locales :** les comptes montrés dans les captures et rapports sont des données de test. Un nouveau clone démarre avec une base vide ; les volumes Docker ne sont pas versionnés.

### Exécution Java hors Docker

```bash
docker compose up -d postgres axonserver pgadmin
java -jar target/bank-account-cqrs-1.0.0.jar
```

L'application utilise PostgreSQL sur `localhost:5433` et Axon Server sur `localhost:8124`. Les variables `DB_URL`, `DB_USER`, `DB_PASSWORD` et `AXON_SERVERS` permettent de remplacer ces valeurs.

### Étape intermédiaire : Event Store JPA

Pour étudier la persistance des événements sans Axon Server :

```bash
docker compose up -d postgres
java -jar target/bank-account-cqrs-1.0.0.jar --spring.profiles.active=jpa
```

Ce profil désactive le connecteur Axon Server ; l'auto-configuration Axon utilise alors le stockage JPA dans PostgreSQL. Il correspond à l'étape intermédiaire du TP. Utiliser une **base distincte** avec `DB_URL` pour cette étape : les Event Stores JPA et Axon Server ne partagent pas leur historique. Le profil de test utilise ce même mécanisme avec une base H2 isolée. La configuration par défaut est l'étape finale avec Axon Server.

## Architecture

```mermaid
flowchart LR
    UI[Interface Web / Swagger] --> CC[AccountCommandController]
    CC --> CG[CommandGateway]
    CG --> AG[AccountAggregate]
    AG --> ES[(Axon Server / Event Store)]
    ES --> EH[AccountEventHandler]
    EH --> DB[(PostgreSQL / projections JPA)]
    UI --> QC[AccountQueryController]
    QC --> QG[QueryGateway]
    QG --> QH[AccountQueryHandler]
    QH --> DB
    EH --> QE[QueryUpdateEmitter]
    QE --> SSE[Flux / SSE]
    SSE --> UI
```

Un seul microservice contient deux côtés séparés par packages. Axon Server fournit le routage des commandes et requêtes et le stockage centralisé des événements via gRPC. La base PostgreSQL contient le modèle de lecture et les jetons du processeur d'événements. Aucun service Eureka, passerelle ou Spring Cloud Config n'est nécessaire aux étapes décrites dans ce devoir.

### Le parcours d'une opération

1. Le contrôleur transforme la requête REST en commande et la transmet au `CommandGateway`.
2. `AccountAggregate` vérifie les règles métier et publie l'événement avec `AggregateLifecycle.apply()`.
3. Axon Server enregistre l'événement. Les `@EventSourcingHandler` font évoluer l'état de l'agrégat.
4. `AccountEventHandler` projette l'événement dans PostgreSQL et signale la nouvelle opération au `QueryUpdateEmitter`.
5. Le `QueryGateway` sert les consultations ; le flux SSE actualise l'interface.

### Organisation du projet

```text
bank-account-cqrs/
├── src/main/java/ma/enset/bank/
│   ├── command/          # Commandes, événements, agrégat et API d'écriture
│   ├── query/            # Entités JPA, projections, requêtes et API de lecture
│   ├── common/           # Statuts, erreurs métier et réponses d'erreur
│   └── config/           # Conservation des détails d'erreur à travers gRPC
├── src/main/resources/
│   ├── static/           # Interface Web et client SSE
│   ├── application.properties
│   └── application-jpa.properties
├── src/test/             # Tests Axon et tests d'intégration REST/JPA
├── scripts/smoke_test.py # Vérification de la stack réelle avec Python standard
├── docs/                 # Audit de design et galerie de 14 captures
├── test-evidence/        # Résumés des vérifications effectuées
├── docker-compose.yml
├── Dockerfile
├── pom.xml
└── TEST-RESULTS.md
```

| Package | Rôle |
| --- | --- |
| `command.commands` | Commandes immuables avec `@TargetAggregateIdentifier` |
| `command.aggregates` | Décisions métier via `@CommandHandler`, publication par `apply` |
| `command.events` | Événements immuables sérialisés en JSON/Jackson |
| `command.controllers`, `command.dto` | API REST d'écriture et validation |
| `query.entities`, `query.repositories` | Entités JPA `Account`, `AccountOperation` et repositories |
| `query.handlers` | Projections `@EventHandler`, lectures `@QueryHandler` |
| `query.queries`, `query.dto` | Requêtes et DTO du relevé |
| `query.controllers` | API REST de lecture et abonnement SSE |

### Règles métier

- Le solde initial est positif ou nul ; chaque crédit/débit est strictement positif.
- Les montants sont des `BigDecimal`, limités à deux décimales et 17 chiffres entiers ; un crédit ne peut pas dépasser la capacité de la colonne SQL. Les réponses JSON exposent les montants sous forme de chaînes décimales pour conserver les centimes dans le navigateur. Les requêtes acceptent des chaînes décimales ou des nombres JSON.
- La devise est un code ISO 4217 valide. Ce TP applique une précision fixe de deux décimales à toutes les devises ; aucune conversion de devise n'est réalisée.
- La création émet `AccountCreatedEvent`, puis `AccountActivatedEvent` : le compte devient automatiquement actif.
- Crédit et débit exigent un compte actif ; un débit ne doit pas dépasser le solde disponible.
- Seuls les statuts `ACTIVE` et `SUSPENDED` peuvent être demandés après création.
- L'agrégat reconstitue son état uniquement avec les `@EventSourcingHandler`. Une commande refusée n'émet aucun événement.
- Les projections sont **éventuellement cohérentes** : une réponse d'écriture confirme l'enregistrement des événements, puis les lectures se mettent à jour de manière asynchrone.
- Le relevé contient les opérations de crédit/débit, triées selon le numéro de séquence de l'agrégat. Le montant initial figure dans l'événement de création, pas dans une opération de crédit fictive.
- Le SSE envoie l'historique puis les nouvelles opérations du compte demandé. L'abonnement est enregistré avant la lecture initiale ; les doublons de cette jonction sont filtrés et les ressources sont libérées à la déconnexion.

## API

| Méthode | URL | Corps / résultat |
| --- | --- | --- |
| POST | `/commands/accounts` | `{"initialBalance":1000.00,"currency":"MAD"}` → 201, `{"id":"..."}` |
| POST | `/commands/accounts/{id}/credit` | `{"amount":250.50}` → 204 |
| POST | `/commands/accounts/{id}/debit` | `{"amount":125.25}` → 204 |
| PATCH | `/commands/accounts/{id}/status` | `{"status":"SUSPENDED"}` ou `{"status":"ACTIVE"}` → 204 |
| GET | `/queries/accounts` | Liste des comptes |
| GET | `/queries/accounts/{id}/statement` | Compte et liste des opérations |
| GET | `/queries/accounts/{id}/watch` | Flux `text/event-stream` d'objets `AccountOperation` |

Les erreurs de validation et de métier utilisent HTTP 400 avec un objet Problem Detail ; un compte inconnu utilise HTTP 404. Les détails d'erreur explicites préservent ces codes lors du transport gRPC. Un timeout de traitement utilise HTTP 503 ; vérifier l'état et l'historique avant de réessayer une écriture après un timeout.

Dans Swagger, créer un compte, copier l'identifiant, créditer, débiter et consulter son relevé. Pour voir le streaming dans un terminal :

```bash
# 1. Créer un compte ; la réponse contient son identifiant.
curl -i -X POST http://localhost:8080/commands/accounts \
  -H 'Content-Type: application/json' \
  -d '{"initialBalance":"1000.00","currency":"MAD"}'

# 2. Remplacer cette valeur par l'identifiant reçu.
ACCOUNT_ID="REMPLACER_PAR_ID"

# 3. Créditer puis consulter le relevé.
curl -i -X POST "http://localhost:8080/commands/accounts/$ACCOUNT_ID/credit" \
  -H 'Content-Type: application/json' \
  -d '{"amount":"250.50"}'

curl "http://localhost:8080/queries/accounts/$ACCOUNT_ID/statement"

# 4. Laisser ce flux ouvert et effectuer un débit depuis l'interface.
curl -N "http://localhost:8080/queries/accounts/$ACCOUNT_ID/watch"
```

## Vérification

```bash
# Tests de l'agrégat et de l'API avec JPA/H2, sans Docker :
mvn test

# Tests HTTP et SSE contre la stack finale en cours d'exécution :
python3 scripts/smoke_test.py --output smoke-results.json
```

Le script crée trois comptes de test et vérifie la création, les projections, le SSE historique et temps réel, le filtrage entre comptes, les validations, les statuts et deux débits concurrents. Il ne supprime pas les données créées.

### Résultats observés

| Vérification | Résultat |
| --- | --- |
| Tests de l'agrégat Axon | **16 réussis** |
| Tests d'intégration REST/JPA | **4 réussis** |
| Contrôles HTTP, SSE et concurrence sur la stack réelle | **9 réussis** |
| Vérifications du frontend | **10 contrôles réussis** : navigation, comptes, opérations, erreurs, clavier et responsive |
| Redémarrage et persistance | Historique conservé et nouvelles commandes acceptées |

Ces résultats correspondent à l'exécution du **4 décembre 2026** ; ils ne constituent pas un statut CI automatique. Consulter le [rapport de test](TEST-RESULTS.md), les [résumés Maven et HTTP/SSE](test-evidence/), le [rapport HTTP/SSE](smoke-results.json) et le [rapport de persistance](persistence-results.json).

### En cas de problème

| Symptôme | Vérification |
| --- | --- |
| Interface indisponible | Consulter `docker compose ps` et `docker compose logs --tail=100 app` ; attendre le premier démarrage |
| Port déjà utilisé | Libérer les ports 8080, 5433, 5050, 8024 ou 8124, ou adapter leur publication dans Compose |
| PgAdmin ne se connecte pas | Depuis son conteneur, utiliser `postgres:5432`, base `bank`, utilisateur `bank` |
| Lecture pas encore actualisée | Attendre le rattrapage de la projection ; après une coupure d'Axon, la reconnexion peut prendre jusqu'à une minute |
| Écriture en timeout | Vérifier le relevé et l'état des services avant de renvoyer la commande |

## Versions et références

Java 21, Spring Boot 3.5.8, Axon Framework 4.12.2, SpringDoc 2.8.13, PostgreSQL 17.6, PgAdmin 9.10 et Axon Server 2024.2.3. Les versions sont fixées pour rendre le TP reproductible.

- [Consigne Classroom](https://classroom.google.com/c/ODg2Mjg0NzYwODI4/a/ODk4MzY5Mzc3Mzk1/details)
- [Démonstration pratique fournie dans le devoir](https://www.youtube.com/watch?v=ZxE9mbvu0og)
- [Intégration Axon / Spring Boot](https://docs.axoniq.io/axon-framework-reference/4.13/spring-boot-integration/)
- [Compatibilité SpringDoc / Spring Boot](https://springdoc.org/v2/)
- [Installation Axon Server Docker](https://docs.axoniq.io/axon-server-reference/v2025.0/axon-server/installation/docker-k8s/)

## Cadre pédagogique

Réalisé dans le cadre du TP4 consacré à CQRS et Event Sourcing. La démonstration de **Mohamed Youssfi** et la consigne du cours sont référencées ci-dessus. Le détail du périmètre vérifié figure dans le [rapport](TEST-RESULTS.md#périmètre).

Application pédagogique locale : les identifiants fournis sont des valeurs de démonstration. L'authentification, les virements, la conversion monétaire et le déploiement en production ne font pas partie de ce TP.

La passe de design applique la méthode **unslop**, créée par **Damir Sokolovsky ([@heydamir](https://x.com/heydamir))**, sous licence [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Les crédits et les neuf passes sont détaillés dans [le rapport de design](docs/DESIGN.md).

<div align="center">

Projet maintenu par [AyoubElho](https://github.com/AyoubElho) · Java 21 · Spring Boot · Axon

</div>
