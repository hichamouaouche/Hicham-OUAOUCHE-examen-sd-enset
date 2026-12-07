# Application bancaire de gestion des bénéficiaires et des virements

**Examen Systèmes Distribués et DevOps**
École Normale Supérieure de l'Enseignement Technique de Mohammedia, Université Hassan II de Casablanca

| | |
|---|---|
| **Réalisé par** | Hicham OUAOUCHE |
| **Filière** | Master SDIA |
| **Module** | Systèmes Distribués et DevOps |
| **Encadré par** | Pr. Mohamed YOUSSFI |
| **Année universitaire** | 2026 - 2027 |
| **Date** | 7 décembre 2026 |

## Sommaire

- [Introduction](#introduction)
- [1. Préparation et organisation du projet](#1-préparation-et-organisation-du-projet)
- [2. Architecture technique et diagramme de classes](#2-architecture-technique-et-diagramme-de-classes)
- [3. Service de gestion des bénéficiaires](#3-service-de-gestion-des-bénéficiaires)
- [4. Service de gestion des virements](#4-service-de-gestion-des-virements)
- [5. Assistant conversationnel et protocole MCP](#5-assistant-conversationnel-et-protocole-mcp)
- [6. Services techniques](#6-services-techniques)
- [7. Interface web](#7-interface-web)
- [8. Pipeline DevOps](#8-pipeline-devops)
- [9. Solution de sécurité proposée](#9-solution-de-sécurité-proposée)
- [Démarrer l'application](#démarrer-lapplication)
- [Conclusion et limites](#conclusion-et-limites)

## Introduction

Ce projet est une preuve de concept (POC) qui permet aux clients d'une banque de gérer leurs **bénéficiaires** et leurs
**virements** depuis le Web ou un mobile. Il repose sur des micro-services appliquant les patterns **CQRS** et
**Event Sourcing**, et intègre un **assistant conversationnel** qui interroge les services métier avec le protocole
**MCP** (Model Context Protocol).

| Question | Livrable | État |
|---|---|---|
| 1. Préparation | Projet Maven multi-modules | Réalisé |
| 2. Conception | Architecture et diagramme de classes | Réalisé |
| 3. Bénéficiaires | `beneficiary-service` | Réalisé et testé |
| 4. Virements | `transfer-service` | Réalisé et testé |
| 5. Assistant | `chat-bot-service` et serveurs MCP | Réalisé et testé |
| 6. Services techniques | Config, Discovery, Gateway | Réalisé et testé |
| 7. Interface web | Application Angular | Réalisé et testé |
| 8. DevOps | Docker, Compose, pipelines, Kubernetes | Compose testé ; résultat de GitHub Actions dans l'onglet Actions ; Jenkins et Kubernetes non exécutés |
| 9. Sécurité | Solution proposée | Conception, non implémentée |

## 1. Préparation et organisation du projet

| Domaine | Technologie |
|---|---|
| Langage et build | Java 21, Maven multi-modules |
| Back-end | Spring Boot 3.5, Spring Cloud 2025.0 |
| CQRS et Event Sourcing | Axon Framework 4.13, Axon Server 2025.2 (broker et Event Store) |
| Assistant | Spring AI 1.1 (client et serveur MCP), OpenAI `gpt-4.1-mini` |
| Persistance (lecture) | H2 en mémoire, Spring Data JPA |
| Interface | Angular 22 |
| DevOps | Docker, Docker Compose, GitHub Actions, Jenkins, Kubernetes |

```
├── pom.xml                  parent : versions et modules
├── config-service/          Spring Cloud Config            :8888
├── discovery-service/       Eureka Server                  :8761
├── gateway-service/         Spring Cloud Gateway           :8080
├── beneficiary-service/     bénéficiaires, serveur MCP     :8081
├── transfer-service/        virements, serveur MCP         :8082
├── chat-bot-service/        assistant, client MCP          :8083
├── frontend/                application Angular            :4200
├── scripts/                 démarrage, données de démo, tests API
├── captures/                captures d'écran
└── docker-compose.yml, Jenkinsfile, .github/workflows/, k8s/
```

Les services métier suivent la même organisation : `command`, `event`, `query`, `domain` (agrégat),
`projection` (modèle de lecture), `web` (API REST) et `mcp` (outils exposés à l'assistant).

## 2. Architecture technique et diagramme de classes

### 2.1 Architecture technique

```mermaid
flowchart TB
  subgraph CLIENTS["Clients"]
    WEB["Application web Angular<br/>:4200"]
    MOB["Client mobile<br/>(même API REST)"]
  end
  GW["gateway-service<br/>Spring Cloud Gateway (réactif) :8080"]
  subgraph TECH["Services techniques"]
    CONF["config-service<br/>Spring Cloud Config :8888"]
    EUR["discovery-service<br/>Eureka Server :8761"]
  end
  subgraph METIER["Micro-services métier (Spring Boot + Axon)"]
    BEN["beneficiary-service :8081<br/>Command | Query | MCP Server"]
    TRF["transfer-service :8082<br/>Command | Query | MCP Server"]
  end
  BOT["chat-bot-service :8083<br/>Spring AI + MCP Client"]
  LLM["LLM OpenAI<br/>gpt-4.1-mini"]
  AXON[("Axon Server :8124<br/>Message Broker + Event Store")]
  DB1[("H2<br/>vue bénéficiaires")]
  DB2[("H2<br/>vue virements")]
  WEB -->|HTTP/JSON| GW
  MOB -->|HTTP/JSON| GW
  GW --> BEN
  GW --> TRF
  GW --> BOT
  BOT -->|MCP lecture| BEN
  BOT -->|MCP lecture| TRF
  BOT -->|HTTPS| LLM
  BEN <-->|commandes, événements, requêtes| AXON
  TRF <-->|commandes, événements, requêtes| AXON
  BEN --> DB1
  TRF --> DB2
  GW -.->|découverte| EUR
  BEN -.-> EUR
  TRF -.-> EUR
  BOT -.-> EUR
  CONF -.->|configuration| METIER
  CONF -.-> GW
  CONF -.-> BOT
```

### 2.2 Diagramme de classes global

```mermaid
classDiagram
  direction LR
  class BeneficiaryAggregate {
    <<Aggregate>>
    -String id
    -boolean deleted
    +handle(CreateBeneficiaryCommand)
    +handle(UpdateBeneficiaryCommand)
    +handle(DeleteBeneficiaryCommand)
    -callRibValidationService(rib) boolean
  }
  class BeneficiaryView {
    <<Read model>>
    +String id
    +String name
    +String firstName
    +String rib
    +PersonType personType
    +Instant createdAt
  }
  class PersonType {
    <<enumeration>>
    PHYSICAL
    MORAL
  }
  class TransferAggregate {
    <<Aggregate>>
    -String id
    -TransferStatus status
    +handle(CreateTransferCommand)
    +handle(ExecuteTransferCommand)
    +handle(RejectTransferCommand)
    +handle(CancelTransferCommand)
    -checkAccountBalance(rib) BigDecimal
    -requireTransition(target)
  }
  class TransferView {
    <<Read model>>
    +String id
    +String beneficiaryId
    +String sourceRib
    +BigDecimal amount
    +String description
    +Instant date
    +TransferType type
    +TransferStatus status
    +String rejectionReason
  }
  class TransferType {
    <<enumeration>>
    NORMAL
    INSTANT
  }
  class TransferStatus {
    <<enumeration>>
    PENDING
    EXECUTED
    REJECTED
    CANCELED
    +canTransitionTo(target) boolean
  }
  class BeneficiaryEvents {
    <<Domain events>>
    BeneficiaryCreatedEvent
    BeneficiaryUpdatedEvent
    BeneficiaryDeletedEvent
  }
  class TransferEvents {
    <<Domain events>>
    TransferCreatedEvent
    TransferExecutedEvent
    TransferRejectedEvent
    TransferCanceledEvent
  }
  BeneficiaryAggregate ..> BeneficiaryEvents : applique
  BeneficiaryEvents ..> BeneficiaryView : projette
  BeneficiaryView --> PersonType
  TransferAggregate ..> TransferEvents : applique
  TransferEvents ..> TransferView : projette
  TransferView --> TransferType
  TransferView --> TransferStatus
  TransferView "0..*" --> "1" BeneficiaryView : beneficiaryId
```

Un virement ne référence un bénéficiaire que par son identifiant (`beneficiaryId`). Aucun service n'accède à la base
de données d'un autre.

### 2.3 CQRS et Event Sourcing

**CQRS** sépare le modèle d'écriture (agrégats qui valident les règles métier) du modèle de lecture (tables H2).
Avec l'**Event Sourcing**, seuls les événements sont enregistrés : l'agrégat est reconstruit en les rejouant, et les
vues H2 sont reconstruites depuis l'Event Store au redémarrage.

```mermaid
sequenceDiagram
  autonumber
  actor C as Client
  participant G as Gateway
  participant API as Controller
  participant AX as Axon Server
  participant AG as Aggregate
  participant P as Projection
  participant DB as H2 (lecture)
  C->>G: POST /api/transfers
  G->>API: routage lb://TRANSFER-SERVICE
  API->>AX: CreateTransferCommand
  AX->>AG: dispatch
  AG->>AG: règles métier (montant, solde)
  AG->>AX: TransferCreatedEvent (stocké)
  API-->>C: 201 Created + id
  AX-->>P: TransferCreatedEvent
  P->>DB: INSERT TransferView
  C->>G: GET /api/transfers
  G->>API: routage
  API->>AX: FindAllTransfersQuery
  AX->>P: dispatch
  P->>DB: SELECT
  P-->>C: liste des virements
```

## 3. Service de gestion des bénéficiaires

Un bénéficiaire est défini par un identifiant, un nom, un prénom, un RIB et un type de personne (`PHYSICAL` ou `MORAL`).

| Commande | Événement | API REST |
|---|---|---|
| `CreateBeneficiaryCommand` | `BeneficiaryCreatedEvent` | `POST /api/beneficiaries` |
| `UpdateBeneficiaryCommand` | `BeneficiaryUpdatedEvent` | `PUT /api/beneficiaries/{id}` |
| `DeleteBeneficiaryCommand` | `BeneficiaryDeletedEvent` | `DELETE /api/beneficiaries/{id}` |

Règles métier :

- le nom (ou la raison sociale) et le type de personne sont obligatoires ;
- le prénom est obligatoire pour une personne physique ;
- le RIB comporte **24 chiffres** et une **clé de contrôle modulo 97** correcte ;
- un bénéficiaire supprimé ne peut plus être modifié.

Une règle non respectée arrête la commande : aucun événement n'est enregistré et l'API répond **422**.
La validation du RIB est simulée par une méthode privée :

```java
private boolean callRibValidationService(String rib) {
    if (rib == null || !rib.matches("\\d{24}")) {
        return false;
    }
    BigInteger base = new BigInteger(rib.substring(0, 22)).multiply(BigInteger.valueOf(100));
    int expectedKey = 97 - base.mod(BigInteger.valueOf(97)).intValue();
    return expectedKey == Integer.parseInt(rib.substring(22));
}
```

### 3.1 Tests via la Gateway et l'interface

<p align="center">
  <img src="captures/30-tests-api-beneficiaires.png" alt="Scénarios de test des bénéficiaires via la Gateway" width="850">
  <br><em>Figure 1 : Scénarios de test des bénéficiaires via la Gateway</em>
</p>

<p align="center">
  <img src="captures/02-beneficiaires-liste.jpg" alt="Liste des bénéficiaires et formulaire de saisie" width="850">
  <br><em>Figure 2 : Liste des bénéficiaires et formulaire de saisie</em>
</p>

<p align="center">
  <img src="captures/03-rib-invalide.jpg" alt="Rejet d'un RIB dont la clé de contrôle est fausse" width="850">
  <br><em>Figure 3 : Rejet d'un RIB dont la clé de contrôle est fausse</em>
</p>

<p align="center">
  <img src="captures/04-beneficiaire-ajoute.jpg" alt="Ajout réussi d'un bénéficiaire" width="850">
  <br><em>Figure 4 : Ajout réussi d'un bénéficiaire</em>
</p>

<p align="center">
  <img src="captures/05-beneficiaire-evenements.jpg" alt="Flux d'événements d'un bénéficiaire" width="850">
  <br><em>Figure 5 : Flux d'événements d'un bénéficiaire</em>
</p>

### 3.2 Tests avec Swagger UI

<p align="center">
  <img src="captures/40-swagger-beneficiaire-201.png" alt="Création avec un RIB valide (201)" width="700">
  <br><em>Figure 6 : Création avec un RIB valide (201)</em>
</p>

<p align="center">
  <img src="captures/41-swagger-rib-422.png" alt="RIB à clé fausse, refusé (422)" width="700">
  <br><em>Figure 7 : RIB à clé fausse, refusé (422)</em>
</p>

<p align="center">
  <img src="captures/42-swagger-recherche-200.png" alt="Recherche par nom complet (200)" width="700">
  <br><em>Figure 8 : Recherche par nom complet (200)</em>
</p>

## 4. Service de gestion des virements

Un virement comporte un identifiant, l'identifiant du bénéficiaire, le RIB du compte débité, un montant, une
description, une date, un type (`NORMAL` ou `INSTANT`) et un état.

Règles à la création :

- montant **strictement supérieur à 100 DH** ;
- solde du compte source supérieur ou égal au montant ;
- RIB du compte débité sur 24 chiffres et bénéficiaire renseigné.

Le solde est simulé par une méthode privée (positions 17 à 22 du RIB divisées par 10). Le compte de démonstration
`007780000000000005000025` dispose ainsi de 5 000 DH.

```java
private BigDecimal checkAccountBalance(String rib) {
    return new BigDecimal(rib.substring(16, 22)).divide(BigDecimal.TEN, 2, RoundingMode.UNNECESSARY);
}
```

### 4.1 Transitions d'état

```mermaid
stateDiagram-v2
  direction LR
  [*] --> PENDING : CreateTransfer (montant > 100 DH et solde suffisant)
  PENDING --> EXECUTED : Execute (automatique si INSTANT)
  PENDING --> REJECTED : Reject (motif)
  PENDING --> CANCELED : Cancel
  EXECUTED --> [*]
  REJECTED --> [*]
  CANCELED --> [*]
```

Seul l'état `PENDING` peut évoluer ; `EXECUTED`, `REJECTED` et `CANCELED` sont finaux. Une transition interdite
renvoie **409 Conflict**. Un virement instantané est exécuté automatiquement après sa création.

### 4.2 Tests via la Gateway et l'interface

<p align="center">
  <img src="captures/31-tests-api-virements.png" alt="Règles de création et transitions testées via la Gateway" width="850">
  <br><em>Figure 9 : Règles de création et transitions testées via la Gateway</em>
</p>

<p align="center">
  <img src="captures/06-virements-liste.jpg" alt="Historique des virements" width="850">
  <br><em>Figure 10 : Historique des virements</em>
</p>

<p align="center">
  <img src="captures/07-virement-montant-invalide.jpg" alt="Refus d'un montant inférieur ou égal à 100 DH" width="850">
  <br><em>Figure 11 : Refus d'un montant inférieur ou égal à 100 DH</em>
</p>

<p align="center">
  <img src="captures/08-virement-solde-insuffisant.jpg" alt="Refus pour solde insuffisant" width="850">
  <br><em>Figure 12 : Refus pour solde insuffisant</em>
</p>

<p align="center">
  <img src="captures/09-virement-cree.jpg" alt="Virement accepté, à l'état « En attente »" width="850">
  <br><em>Figure 13 : Virement accepté, à l'état « En attente »</em>
</p>

<p align="center">
  <img src="captures/10-virement-transitions-evenements.jpg" alt="Virements exécuté, rejeté et annulé, avec leurs événements" width="850">
  <br><em>Figure 14 : Virements exécuté, rejeté et annulé, avec leurs événements</em>
</p>

<p align="center">
  <img src="captures/33-tests-unitaires.png" alt="Tests unitaires : 23 réussis" width="850">
  <br><em>Figure 15 : Tests unitaires : 23 réussis</em>
</p>

### 4.3 Tests avec Swagger UI

<p align="center">
  <img src="captures/43-swagger-virement-201.png" alt="Virement de 1 500 DH accepté (201)" width="700">
  <br><em>Figure 16 : Virement de 1 500 DH accepté (201)</em>
</p>

<p align="center">
  <img src="captures/44-swagger-montant-422.png" alt="Montant de 100 DH refusé (422)" width="700">
  <br><em>Figure 17 : Montant de 100 DH refusé (422)</em>
</p>

<p align="center">
  <img src="captures/45-swagger-solde-422.png" alt="Solde insuffisant pour 9 000 DH (422)" width="700">
  <br><em>Figure 18 : Solde insuffisant pour 9 000 DH (422)</em>
</p>

<p align="center">
  <img src="captures/46-swagger-execute-200.png" alt="Exécution du virement (200)" width="700">
  <br><em>Figure 19 : Exécution du virement (200)</em>
</p>

<p align="center">
  <img src="captures/47-swagger-transition-409.png" alt="Annulation d'un virement exécuté, interdite (409)" width="700">
  <br><em>Figure 20 : Annulation d'un virement exécuté, interdite (409)</em>
</p>

<p align="center">
  <img src="captures/48-swagger-evenements-200.png" alt="Événements du virement relus dans l'Event Store (200)" width="700">
  <br><em>Figure 21 : Événements du virement relus dans l'Event Store (200)</em>
</p>

## 5. Assistant conversationnel et protocole MCP

Chaque service métier embarque un **serveur MCP** (Streamable HTTP, `/mcp`) et `chat-bot-service` est le
**client MCP**. Les outils exposés utilisent uniquement la partie lecture : l'assistant ne peut modifier aucune donnée.

```mermaid
sequenceDiagram
  autonumber
  actor U as Client
  participant B as chat-bot-service
  participant L as LLM (OpenAI)
  participant M as MCP Server (transfer-service)
  participant Q as Query side
  Note over B,M: Au démarrage : initialize + tools/list
  U->>B: « Quels virements sont en attente ? »
  B->>L: question + définition des outils MCP
  L-->>B: appel list_transfers_by_status(PENDING)
  B->>M: tools/call (Streamable HTTP /mcp)
  M->>Q: FindTransfersByStatusQuery
  Q-->>M: List TransferDto
  M-->>B: résultat JSON
  B->>L: résultat de l'outil
  L-->>B: réponse en français
  B-->>U: réponse + outils utilisés
```

| Service | Outils MCP |
|---|---|
| Bénéficiaires | `list_beneficiaries`, `search_beneficiaries`, `get_beneficiary_by_id`, `get_beneficiary_by_rib` |
| Virements | `list_transfers`, `get_transfer_by_id`, `list_transfers_by_beneficiary`, `list_transfers_by_status`, `get_transfer_statistics` |

La clé du fournisseur du modèle n'est jamais écrite dans le code : elle est lue dans `OPENAI_API_KEY`.

<p align="center">
  <img src="captures/32-mcp-tools.png" alt="Découverte des outils sur les deux serveurs MCP" width="850">
  <br><em>Figure 22 : Découverte des outils sur les deux serveurs MCP</em>
</p>

<p align="center">
  <img src="captures/12-assistant-beneficiaires.jpg" alt="Question sur les bénéficiaires, avec l'outil appelé" width="850">
  <br><em>Figure 23 : Question sur les bénéficiaires, avec l'outil appelé</em>
</p>

<p align="center">
  <img src="captures/13-assistant-virements.jpg" alt="Questions sur les virements" width="850">
  <br><em>Figure 24 : Questions sur les virements</em>
</p>

<p align="center">
  <img src="captures/14-assistant-lecture-seule.jpg" alt="Demande d'annulation refusée : lecture seule" width="850">
  <br><em>Figure 25 : Demande d'annulation refusée : lecture seule</em>
</p>

## 6. Services techniques

### 6.1 Config Service

Spring Cloud Config en mode `native` : les fichiers sont dans `config-service/src/main/resources/config`.

<p align="center">
  <img src="captures/16-config-server.png" alt="Configuration servie par le Config Server (extrait)" width="850">
  <br><em>Figure 26 : Configuration servie par le Config Server (extrait)</em>
</p>

### 6.2 Discovery Service

Les services s'enregistrent dans **Eureka** ; la Gateway les trouve par leur nom logique.

<p align="center">
  <img src="captures/15-eureka.jpg" alt="Services enregistrés dans Eureka" width="700">
  <br><em>Figure 27 : Services enregistrés dans Eureka</em>
</p>

### 6.3 API Gateway

**Spring Cloud Gateway** réactive : routage par préfixe d'URL, répartition de charge et CORS.

### 6.4 Documentation des API et Axon Server

<p align="center">
  <img src="captures/17-swagger-beneficiaires.png" alt="API du service des bénéficiaires" width="700">
  <br><em>Figure 28 : API du service des bénéficiaires</em>
</p>

<p align="center">
  <img src="captures/18-swagger-virements.png" alt="API du service des virements" width="700">
  <br><em>Figure 29 : API du service des virements</em>
</p>

<p align="center">
  <img src="captures/19-axon-dashboard.jpg" alt="Axon Server : services connectés" width="850">
  <br><em>Figure 30 : Axon Server : services connectés</em>
</p>

<p align="center">
  <img src="captures/21-axon-event-store.jpg" alt="Axon Server : Event Store" width="850">
  <br><em>Figure 31 : Axon Server : Event Store</em>
</p>

## 7. Interface web

Application **Angular** avec quatre écrans : tableau de bord, bénéficiaires, virements et assistant. Tous les appels
passent par la Gateway (port 8080).

<p align="center">
  <img src="captures/01-dashboard.jpg" alt="Tableau de bord" width="850">
  <br><em>Figure 32 : Tableau de bord</em>
</p>

<p align="center">
  <img src="captures/11-dashboard-apres-tests.jpg" alt="Tableau de bord après les tests" width="850">
  <br><em>Figure 33 : Tableau de bord après les tests</em>
</p>

## 8. Pipeline DevOps

Chaque service possède un `Dockerfile` (JRE 21 Alpine, utilisateur non privilégié, contrôle de santé). L'application
Angular est servie par Nginx. Docker Compose démarre les huit conteneurs dans l'ordre.

<p align="center">
  <img src="captures/34-docker-compose.png" alt="Les huit conteneurs en fonctionnement" width="850">
  <br><em>Figure 34 : Les huit conteneurs en fonctionnement</em>
</p>

<p align="center">
  <img src="captures/22-docker-application.jpg" alt="Application servie par le conteneur Nginx" width="850">
  <br><em>Figure 35 : Application servie par le conteneur Nginx</em>
</p>

<p align="center">
  <img src="captures/23-docker-eureka.jpg" alt="Services conteneurisés dans Eureka" width="850">
  <br><em>Figure 36 : Services conteneurisés dans Eureka</em>
</p>

```mermaid
flowchart LR
  A["git push<br/>(main)"] --> B["Build Maven<br/>mvn clean verify"]
  B --> C["Tests unitaires<br/>Axon Test Fixture"]
  A --> D["Build Angular<br/>ng build"]
  C --> E["Images Docker<br/>7 services"]
  D --> E
  E --> F["Registry GHCR"]
  F --> G{"Déploiement"}
  G --> H["Docker Compose"]
  G --> I["Kubernetes"]
```

| Étape | Commande |
|---|---|
| Compilation et tests | `mvn -B clean verify` |
| Front-end | `npm ci` puis `ng build` |
| Images | construction et publication sur GHCR (branche `main`) |
| Déploiement | `docker compose up -d --wait` sur un runner auto-hébergé (variable `DEPLOY_ENABLED=true`) |

Fichiers fournis : `.github/workflows/ci-cd.yml`, `Jenkinsfile` et `k8s/bank-platform.yaml`. Le pipeline GitHub Actions
s'exécute à chaque push sur `main` (voir l'onglet Actions) ; le pipeline Jenkins et les manifests Kubernetes n'ont pas
été exécutés.

## 9. Solution de sécurité proposée

Cette solution est proposée pour une mise en production ; elle n'est pas implémentée dans le POC.

```mermaid
flowchart TB
  U["Client web / mobile"]
  KC["Keycloak<br/>OpenID Connect<br/>rôles CLIENT, ADMIN"]
  U <-->|"1. login PKCE<br/>2. JWT"| KC
  U -->|"3. HTTPS + JWT"| GW
  subgraph ZT["Réseau privé : mTLS"]
    GW["API Gateway<br/>validation JWT, CORS, rate limiting"]
    BOT["chat-bot-service"]
    BIZ["beneficiary / transfer-service<br/>Resource Servers"]
    AX[("Axon Server<br/>TLS + contrôle d'accès")]
    GW --> BOT
    GW -->|JWT relayé| BIZ
    BOT -->|"MCP + JWT"| BIZ
    BIZ --> AX
  end
  V["Vault / Secrets K8s"] -.->|clé OpenAI| BOT
```

### 9.1 Authentification

- **Keycloak** (OAuth 2.0 / OpenID Connect), flux Authorization Code avec PKCE, MFA pour les opérations sensibles.
- Jetons **JWT** de courte durée avec jeton de rafraîchissement.

### 9.2 Contrôle des accès

La Gateway et chaque service sont des Resource Servers Spring Security. Un client ne voit que ses propres données :
son identifiant est déduit du jeton, jamais du corps de la requête.

| Opération | CLIENT | ADMIN |
|---|---|---|
| Gérer ses bénéficiaires | Oui | Non |
| Créer ou annuler son virement | Oui | Non |
| Exécuter ou rejeter un virement | Non | Oui (ou système) |
| Interroger l'assistant sur ses données | Oui | Non |
| Consulter les métriques et l'Event Store | Non | Oui |

### 9.3 Protection des communications

- **HTTPS** à l'entrée, **mTLS** entre les services.
- TLS et contrôle d'accès sur **Axon Server**.
- Réseau privé : seuls la Gateway et le front-end sont exposés ; `/mcp`, `/actuator` et la console H2 restent internes.
- Secrets dans **Vault** ou des Secrets Kubernetes, jamais dans le dépôt.

### 9.4 Risques propres à l'assistant

- Outils MCP en lecture seule, filtrés selon l'identité de l'utilisateur.
- Les données lues sont traitées comme non fiables, contre l'injection de prompt.
- Masquage des RIB envoyés au fournisseur du modèle, journalisation et limitation de débit.

## Démarrer l'application

### Avec Docker Compose

```bash
cp .env.example .env          # renseigner OPENAI_API_KEY
mvn clean package
docker compose up -d --build
```

Interface : http://localhost:4200

### En local

```bash
docker run -d --name bank-axon-server -p 8024:8024 -p 8124:8124 -e AXONIQ_AXONSERVER_STANDALONE=true axoniq/axonserver:2025.2.14
mvn clean package
export OPENAI_API_KEY=...      # ne jamais committer
scripts/run-local.sh start     # scripts/run-local.sh stop pour arrêter
cd frontend && npm install && npx ng serve
scripts/seed-demo.sh           # données de démonstration (autre terminal, à la racine)
```

### API (via la Gateway, http://localhost:8080)

| Méthode | URL | Description |
|---|---|---|
| GET / POST | `/api/beneficiaries` | Lister / créer |
| GET | `/api/beneficiaries/search?q=` | Rechercher |
| GET / PUT / DELETE | `/api/beneficiaries/{id}` | Consulter / modifier / supprimer |
| GET | `/api/beneficiaries/{id}/events` | Événements |
| GET / POST | `/api/transfers` | Lister (`?status=`, `?beneficiaryId=`) / créer |
| POST | `/api/transfers/{id}/execute`, `/reject`, `/cancel` | Transitions d'état |
| GET | `/api/transfers/statistics`, `/api/transfers/{id}/events` | Statistiques, historique |
| POST | `/api/chat` | `{"message": "...", "conversationId": null}` |

Swagger : http://localhost:8081/swagger-ui.html et http://localhost:8082/swagger-ui.html

## Conclusion et limites

Le POC couvre la gestion des bénéficiaires et des virements avec CQRS et Event Sourcing, l'assistant connecté par MCP,
les services techniques Spring Cloud, l'interface Angular et le déploiement par Docker Compose.

| Limite | Amélioration proposée |
|---|---|
| Validation du RIB et solde simulés | Appels REST aux services bancaires, avec circuit breaker |
| Existence du bénéficiaire non vérifiée à la création d'un virement | Requête vers le service des bénéficiaires |
| Pas d'authentification | Mettre en œuvre la solution de la partie 9 |
| Vues H2 en mémoire | PostgreSQL |
| Pas de débit réel à l'exécution | Service de comptes et saga avec compensation |
| Observabilité limitée | OpenTelemetry, Prometheus et Grafana |
