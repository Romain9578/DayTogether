# DayTogether

**Agenda familial pour Android · Projet universitaire de Licence 3 Informatique**

Un rendez-vous noté dans un calendrier et une liste de préparatifs conservée ailleurs sont difficiles à retrouver ensemble. DayTogether réunit les événements de la famille et les tâches qui les accompagnent. Les couleurs des profils permettent de repérer les rendez-vous de chacun, et les checklists rattachées à un événement permettent d’en suivre les préparatifs depuis sa fiche.

## Aperçu de l’application

Les captures ont été réalisées dans DayTogether. Cliquer sur une image ouvre la capture en taille réelle.

| Accueil | Calendrier mensuel | Profils |
| :---: | :---: | :---: |
| <a href="store/screenshots/01_accueil.png"><img src="store/screenshots/01_accueil.png" width="220" alt="Accueil dans DayTogether"></a> | <a href="store/screenshots/02_calendrier.png"><img src="store/screenshots/02_calendrier.png" width="220" alt="Calendrier mensuel dans DayTogether"></a> | <a href="store/screenshots/03_profils.png"><img src="store/screenshots/03_profils.png" width="220" alt="Profils dans DayTogether"></a> |

| Checklists | Détail d’un événement | Interface en mode clair |
| :---: | :---: | :---: |
| <a href="store/screenshots/04_checklists.png"><img src="store/screenshots/04_checklists.png" width="220" alt="Checklists dans DayTogether"></a> | <a href="store/screenshots/05_evenement.png"><img src="store/screenshots/05_evenement.png" width="220" alt="Détail d’un événement dans DayTogether"></a> | <a href="store/screenshots/06_mode_clair.png"><img src="store/screenshots/06_mode_clair.png" width="220" alt="Interface en mode clair dans DayTogether"></a> |

## Fonctionnalités

| Espace | Fonctionnalités |
| --- | --- |
| **Accueil** | Date du jour, résumé des événements et des tâches restantes, prochains événements par ordre chronologique et création rapide. |
| **Calendrier** | Navigation mensuelle, sélection d’une date, retour à aujourd’hui, marqueurs aux couleurs des profils et création d’événement à la date sélectionnée. |
| **Profils et événements** | Profils avec nom, initiales et choix parmi huit couleurs. Création, modification et suppression des événements, qui comportent un titre, une description facultative, une date, une heure, un profil et une catégorie. La suppression d’un profil lié à des éléments est bloquée. |
| **Filtres** | Sélection de plusieurs profils et d’une catégorie. Les critères se combinent, s’appliquent à l’accueil et au calendrier et peuvent être réinitialisés. |
| **Checklists** | Listes communes ou associées à un profil, gestion des tâches, compteurs et progression. Plusieurs listes peuvent être rattachées à un événement, et ses détails donnent accès à leurs tâches. |
| **Jours fériés** | Jours fériés de France métropolitaine, signalés par un losange et affichés indépendamment des filtres. Leur affichage se règle dans les paramètres. |
| **Rappels** | Notification à l’heure de l’événement ou 5, 15, 30 minutes, 1 heure ou 1 jour avant. Un appui sur la notification ouvre les détails de l’événement. |

L’interface est disponible en français et en anglais, avec des thèmes clair et sombre. La navigation s’adapte à la largeur de la fenêtre. En paysage, les formulaires de saisie utilisent un dialogue plein écran avec un défilement commun au titre, aux champs et aux actions.

## Stack technique et architecture

Kotlin, Jetpack Compose, Material 3 et Navigation Compose pour l’interface. AndroidX Lifecycle, ViewModel, coroutines et `StateFlow` pour l’état. Room sur SQLite pour la persistance, Retrofit et Gson pour l’API des jours fériés. Gradle et son wrapper assurent la compilation. Android 8.0 (API 26) est la version minimale, avec compilation et cible configurées sur l’API 37.

```mermaid
flowchart LR
    UI["Écrans Compose"] -->|Actions utilisateur| VM["ViewModels"]
    VM -->|"État : StateFlow"| UI
    VM -->|Lecture et écriture| Repo["Repositories"]
    Repo --> DAO["DAO Room"]
    DAO --> DB[("SQLite locale")]
    Repo -->|Jours fériés| Client["Client Retrofit"]
    Client --> API["API calendrier.api.gouv.fr"]
    VM -->|Planification des rappels| Scheduler["Programmation Android"]
```

Compose collecte les flux d’état en tenant compte du cycle de vie. Les ViewModels appliquent les actions et délèguent l’accès aux données aux repositories. Les DAO et les entités Room restent dans la couche de persistance. `SavedStateHandle` conserve certains états temporaires, dont les brouillons et les filtres, lorsqu’Android restaure la tâche.

## Organisation du dépôt

Le module Android `:app` contient le code sous `app/src/main/java/com/daytogether/app/`.

| Emplacement | Rôle |
| --- | --- |
| `ui/` | Écrans, formulaires, navigation, composants Material 3 et thèmes. |
| `presentation/` | ViewModels et états des écrans. |
| `data/model/`, `data/repository/` | Modèles de données et accès aux sources locales ou réseau. |
| `data/local/`, `data/remote/` | Base Room, entités, DAO et client HTTP des jours fériés. |
| `reminder/` | Programmation des alarmes, réception des signaux Android et affichage des notifications. |
| [`app/src/main/res/`](app/src/main/res/) | Ressources d’interface, icônes et traductions françaises et anglaises. |
| [`app/schemas/`](app/schemas/) | Schémas Room exportés pour les versions 1 à 6. |
| [`app/src/test/`](app/src/test/), [`app/src/androidTest/`](app/src/androidTest/) | Tests unitaires et tests instrumentés. |

## Persistance et migrations

La base locale `daytogether.db` est en **version 6**. Elle stocke les profils, les événements, les checklists, leurs tâches et le cache des jours fériés.

| Migration | Évolution |
| --- | --- |
| 1 → 2 | Ajout des événements et de leur association à un profil. |
| 2 → 3 | Ajout des checklists et de leurs tâches. |
| 3 → 4 | Ajout du réglage de rappel pour les événements. Les événements existants conservent l’option « Aucun rappel ». |
| 4 → 5 | Ajout du cache des jours fériés. |
| 5 → 6 | Ajout d’une colonne `eventId` facultative et indexée dans les checklists. La clé étrangère utilise `ON DELETE SET NULL`. |

Room génère les migrations de 1 à 5. La migration 5 → 6 ajoute la colonne sur place. Les listes existantes restent indépendantes et la suppression d’un événement dissocie ses checklists tout en conservant leurs tâches et leur progression. La configuration de la base enregistre ce parcours de migrations sans repli destructif.

## Fonctionnement hors connexion

Les profils, événements, checklists et filtres fonctionnent sans connexion. Les rappels sont programmés localement. Pour les jours fériés, DayTogether interroge en HTTPS l’API publique `calendrier.api.gouv.fr` pour l’année affichée et conserve le résultat dans Room. Une année déjà téléchargée reste consultable hors ligne. Après 30 jours, l’application tente une actualisation et utilise les données en cache si le réseau échoue. Pour une année sans données valides, le calendrier indique que les jours fériés sont indisponibles et propose de réessayer.

## Permissions Android et notifications

| Permission | Usage |
| --- | --- |
| `INTERNET` | Récupérer les jours fériés de France métropolitaine. |
| `POST_NOTIFICATIONS` | Afficher les notifications de rappel, avec autorisation de l’utilisateur à partir d’Android 13. |
| `SCHEDULE_EXACT_ALARM` | Programmer un rappel à l’heure exacte lorsque l’accès est accordé sur les versions concernées d’Android. Une alarme approximative peut prendre le relais et arriver avec un retard. |
| `RECEIVE_BOOT_COMPLETED` | Reprogrammer les rappels futurs après le redémarrage de l’appareil. |

L’utilisateur peut gérer les autorisations dans **Paramètres → Notifications**. DayTogether actualise les rappels après modification d’un événement, les annule après suppression et ignore les échéances déjà passées. La notification affiche le titre, la date, l’heure et le profil. Si un brouillon est ouvert, l’ouverture des détails attend sa fermeture volontaire.

## Compiler, installer et tester

Depuis la racine du dépôt sous Windows, avec le SDK Android configuré dans Android Studio.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
.\gradlew.bat testDebugUnitTest
```

`assembleDebug` produit `app/build/outputs/apk/debug/app-debug.apk`. `installDebug` requiert un appareil ou un émulateur déjà connecté. Les tests unitaires s’exécutent sur la machine de développement.

### Tests instrumentés isolés

Un incident de disparition des données après une exécution des tests instrumentés a motivé la séparation des variantes. L’application habituelle utilise `com.daytogether.app`, tandis que les tests ciblent **DayTogether Test** (`com.daytogether.app.instrumentation`), qui dispose de son propre stockage Android. `IsolatedTestRunner` contrôle ce paquet avant de lancer les tests. Les tests Room utilisent des bases temporaires distinctes de la base utilisateur.

```powershell
.\gradlew.bat assembleInstrumentation assembleInstrumentationAndroidTest
.\gradlew.bat :app:connectedInstrumentationAndroidTest
```

La première commande assemble les APK sans appareil. La seconde exécute les tests de la variante isolée sur un appareil ou un émulateur déjà connecté.

### Derniers résultats disponibles

| Suite | Réussis | Échecs | Ignorés |
| --- | ---: | ---: | ---: |
| Unitaires · `testDebugUnitTest` | 45 | 0 | 0 |
| Instrumentés isolés · `connectedInstrumentationAndroidTest` | 6 | 0 | 0 |

Les chiffres proviennent des derniers rapports locaux, dans `app/build/reports/tests/testDebugUnitTest/index.html` et `app/build/reports/androidTests/connected/instrumentation/index.html`. Le rapport instrumenté comprend le test de migration 5 → 6. Les validations manuelles et l’historique des vérifications figurent dans [AI_LOG.md](AI_LOG.md).

## Limites actuelles

- Les données sont locales. DayTogether ne synchronise ni les appareils ni les utilisateurs. Les réglages de sauvegarde et de transfert d’Android sont décrits dans la politique de confidentialité.
- Les restrictions Android peuvent décaler ou empêcher la remise d’un rappel. Certains scénarios restent à valider sur appareil, dont la réception après redémarrage et sans accès aux alarmes exactes.
- Les jours fériés se limitent à la France métropolitaine. Leurs noms sont fournis en français par l’API.
- Le comportement des formulaires avec le clavier en paysage après la dernière correction et la restauration des brouillons après une interruption réelle du processus restent à confirmer sur appareil.

## Évolutions possibles

- Proposer des événements récurrents et des rappels multiples.
- Étudier l’import et l’export au format iCalendar.
- Envisager un partage familial entre appareils, avec un mécanisme d’accès et de synchronisation adapté.
- Compléter la validation sur appareil avec des essais de recréation de processus, d’accessibilité et de notifications.

## Livrables

Le [dossier store/](store/) rassemble les textes de présentation, l’icône et les captures. La [politique de confidentialité](store/privacy_policy.md) décrit le stockage local, les sauvegardes Android, les permissions et l’accès à l’API des jours fériés.
