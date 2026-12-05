# DayTogether

DayTogether est une application Android d’agenda familial réalisée dans le cadre d’un projet universitaire. Elle vise à réunir le planning et les listes de tâches de la famille dans une même application.

## Fonctionnalités prévues


## État du projet

Le module Android `:app` propose cinq onglets Compose et Material 3. Le calendrier permet de parcourir les mois et de sélectionner un jour. L’onglet Profils permet de créer un profil, de choisir parmi huit couleurs pastel, de modifier le nom et la couleur, puis de supprimer le profil après confirmation. Chaque carte affiche les initiales et la couleur du profil. Les noms vides sont refusés et la saisie est limitée à 30 caractères. Les profils sont enregistrés localement dans Room et restent disponibles après fermeture de l’application.

La gestion des profils a été validée manuellement par l’utilisateur sur l’émulateur Android. Les essais ont confirmé la création, le choix des couleurs, l’affichage des initiales, la modification du nom et de la couleur, la suppression, le blocage des noms vides et la conservation des profils après arrêt et relance. Les résultats détaillés figurent dans [AI_LOG.md](AI_LOG.md).

Les événements peuvent être créés depuis l’accueil ou le calendrier, avec un titre obligatoire, une description facultative, une date, une heure, un profil et une catégorie. L’accueil liste les prochains événements dans l’ordre chronologique. Le calendrier indique les jours concernés avec les couleurs des profils, et la date sélectionnée est proposée à la création. Une carte ouvre les détails et donne accès à la modification et à la suppression avec confirmation.

Les filtres d’événements sont partagés entre l’accueil et le calendrier. Ils permettent de choisir plusieurs profils et une catégorie parmi Travail, Études, Santé, Famille, Loisirs et Autre. Les deux critères se combinent et s’appliquent également aux indicateurs de couleur du calendrier. Les critères actifs sont affichés, un bouton permet de les réinitialiser et un message apparaît si aucun événement ne correspond. La sélection est conservée lors d’un changement d’onglet ou d’une rotation. L’utilisateur a validé ces comportements sur émulateur Android, ainsi que le filtrage par profil ou par catégorie, leur combinaison, la sélection de plusieurs profils, le message sans résultat, la réinitialisation et les indicateurs de couleur. Les résultats détaillés figurent dans [AI_LOG.md](AI_LOG.md).

La base Room version 6 ajoute un lien facultatif entre une checklist et un événement. La version 5 a ajouté le cache des jours fériés. La version 4 a ajouté le rappel de chaque événement. Les migrations successives conservent les profils, les événements, les checklists et les tâches. Les événements existants ont la valeur « Aucun rappel » après la migration. Si un profil est associé à des événements ou à des checklists, une fenêtre explique qu’il faut d’abord réattribuer ou supprimer les éléments associés.

L’utilisateur a validé sur émulateur la conservation des anciens profils lors de la migration, la gestion des événements, les sélecteurs, les affichages sur l’accueil et le calendrier, les couleurs, la persistance au redémarrage, le refus d’un titre vide et la protection des profils associés. Les résultats détaillés figurent dans [AI_LOG.md](AI_LOG.md).

L’onglet Checklists propose des listes communes à la famille ou liées à un profil. On peut créer, renommer, réattribuer ou supprimer une liste après confirmation. Chaque liste affiche sa progression et le nombre de tâches terminées et restantes. Le détail permet d’ajouter, modifier, supprimer, cocher et décocher les tâches. Les titres et tâches vides sont refusés. Les listes et leurs tâches sont enregistrées localement dans Room.

Le formulaire de checklist permet de choisir un événement ou de retirer le lien avec « Aucun événement ». Plusieurs checklists peuvent partager le même événement. Ses détails affichent leur progression et ouvrent directement les tâches. La suppression d’un événement dissocie ses checklists. Leurs tâches, leur progression et leurs éventuels profils sont conservés. Les checklists existantes restent indépendantes après la migration 5 → 6.

La gestion des checklists a été validée manuellement par l’utilisateur sur l’émulateur Android. Les essais ont confirmé la gestion des listes et des tâches, la progression, la protection des profils associés et la conservation des tâches et de leur état après redémarrage. Les profils et événements existants ont été conservés après la migration Room. Les dix vérifications sont détaillées dans [AI_LOG.md](AI_LOG.md).

### Jours fériés français

Le calendrier charge les jours fériés de France métropolitaine pour l’année affichée depuis l’[API officielle](https://calendrier.api.gouv.fr/jours-feries/). Un losange les distingue des événements personnels. La date sélectionnée affiche le nom officiel du jour férié, tel que fourni en français par l’API. Les événements personnels restent visibles le même jour. Les filtres de profils et de catégories s’appliquent aux événements personnels.

L’option **Afficher les jours fériés français** dans **Paramètres** est activée par défaut. Une année récupérée reste consultable hors connexion. Le cache Room est réutilisé pendant 30 jours avant une tentative d’actualisation, et les données déjà présentes restent disponibles en cas d’échec. Sans cache ni réponse valide, le calendrier propose de réessayer. Une erreur de lecture du cache produit le même état. Si certaines dates du cache sont invalides, les dates valides restent consultables pendant la tentative d’actualisation.

Sur l’émulateur Android, l’utilisateur a validé l’affichage des jours fériés en 2026 et 2027, leur marqueur distinct, le maintien des événements personnels, l’indépendance des filtres de profils, le réglage d’affichage et la consultation en mode avion. La persistance après redémarrage reste à vérifier. Les résultats détaillés figurent dans [AI_LOG.md](AI_LOG.md).

### Rappels d’événements

Le formulaire propose un rappel à l’heure de l’événement ou 5, 15, 30 minutes, 1 heure ou 1 jour avant. Le choix apparaît dans les détails. La notification affiche le titre, la date, l’heure et le profil. Si un formulaire est ouvert, l’événement indiqué attend la fermeture du formulaire. Une notification concernant un événement supprimé est ignorée. Si la programmation échoue après l’enregistrement, un message permet de réessayer sans enregistrer une deuxième fois.

Dans **Paramètres → Notifications**, l’utilisateur peut autoriser les notifications et gérer l’accès aux alarmes exactes. Sans cet accès, Android peut retarder le rappel. DayTogether remet en place les rappels futurs après le redémarrage du téléphone et les actualise lors des modifications d’événements. Un rappel déjà dépassé au moment de la programmation est ignoré. Les restrictions Android, dont l’arrêt forcé de l’application et le blocage des notifications, peuvent empêcher la réception.

#### Validation manuelle des rappels

L’utilisateur a validé sur émulateur Android la gestion des autorisations, la réception à l’heure en arrière-plan, l’ouverture de l’événement depuis la notification, la réception après modification de l’heure et l’annulation après suppression. Les résultats détaillés figurent dans [AI_LOG.md](AI_LOG.md).

#### Tests restant à effectuer

- Redémarrage de l’appareil avec un rappel futur, puis vérification de sa réception sans rouvrir DayTogether.
- Réception d’un rappel sans accès aux alarmes exactes, avec vérification du message sur les retards possibles et de l’absence de doublon.
- Exécution sur appareil du test instrumenté de migration Room 3 → 4, précédemment compilé.

L’application prend en charge Android 8.0 (API 26) et versions ultérieures. Le projet configure les SDK de compilation et cible sur l’API 37.

L’interface suit le thème clair ou sombre du système. Les chaînes françaises par défaut se trouvent dans `res/values/strings.xml` et les traductions anglaises dans `res/values-en/strings.xml`. Le ViewModel de l’écran Profils expose un `StateFlow` et passe par le repository pour accéder à Room. Les schémas des versions 1 à 6 de la base se trouvent dans `app/schemas/`.

### Interface et navigation

L’accueil présente la date, le nombre d’événements du jour et les tâches restantes dans les checklists. Le bouton flottant ajoute un événement. Les cartes reprennent la couleur du profil, et le calendrier propose un retour direct à aujourd’hui tout en conservant les marqueurs d’événements et de jours fériés.

Les écrans Profils et Checklists utilisent des lignes plus compactes. Les checklists affichent la progression en pourcentage ainsi que les compteurs. Les paramètres sont organisés en sections Calendrier, Notifications et À propos. Les formulaires partagent des espacements et un défilement adaptés à la saisie.

La barre de navigation reste en bas en portrait et se place sur le côté en paysage lorsque la fenêtre est suffisamment large. DayTogether utilise une icône de lanceur adaptative avec une variante monochrome.

## Structure de packages proposée

Sous `app/src/main/java/com/daytogether/app/` :

| Package | Responsabilité |
| --- | --- |
| `ui.calendar`, `ui.profile`, `ui.event`, `ui.checklist` | Écrans Compose et composants propres à chaque fonctionnalité |
| `ui.components`, `ui.theme` | Composants partagés et thème Material 3 |
| `presentation.calendar`, `presentation.profile`, `presentation.event`, `presentation.checklist` | ViewModels et états des écrans |
| `data.model` | Modèles utilisés dans les échanges avec les repositories |
| `data.repository` | Accès aux données et conversion des entités Room en modèles |
| `data.local` | Base Room, DAO et entités |
| `reminder` | Planification des rappels et affichage des notifications Android |

Les événements de l’interface sont transmis au ViewModel, qui appelle le repository. Le repository accède à Room et renvoie des données que le ViewModel transforme en état d’affichage.

## Compilation

Depuis la racine du dépôt sous Windows, avec le SDK Android configuré dans Android Studio :

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

### Tests instrumentés isolés

L’application normale conserve l’identifiant `com.daytogether.app`. Les tests ciblent **DayTogether Test** (`com.daytogether.app.instrumentation`), qui dispose de son propre stockage. Le runner vérifie le paquet cible avant de lancer les tests. Les tests Room utilisent chacun un fichier temporaire au nom unique dans ce stockage.

Compiler la variante et son APK de tests, puis vérifier que la tâche connectée existe, sans installer d’APK :

```powershell
.\gradlew.bat assembleInstrumentation assembleInstrumentationAndroidTest
.\gradlew.bat help --task :app:connectedInstrumentationAndroidTest
```

Après création des données témoins et autorisation d’exécuter les tests, utiliser la tâche dédiée sur l’émulateur :

```powershell
.\gradlew.bat :app:connectedInstrumentationAndroidTest
```

Après le test, ouvrir l’application normale pour vérifier la conservation des données témoins.

### Validation du 4 décembre 2026

Les rapports de cette validation indiquent 28 tests unitaires et 5 tests instrumentés isolés réussis. L’utilisateur a vérifié manuellement la conservation des profils, événements, checklists et tâches après fermeture de l’application, redémarrage de l’émulateur et exécution des tests instrumentés isolés.

Après les corrections de l’audit de `46f7797`, la compilation debug a réussi et les nouveaux rapports indiquent 40 tests unitaires et 5 tests instrumentés isolés réussis. Les détails et les essais de relance figurent dans [AI_LOG.md](AI_LOG.md).

Après installation des corrections, l’utilisateur a confirmé le 4 décembre 2026 la conservation des profils, événements et checklists, avec une progression toujours affichée à 33 % pour la checklist vérifiée. Les jours fériés s’affichaient correctement. Après activation des permissions Android, une notification a été reçue. Le clic a préservé le brouillon en cours et les détails de l’événement se sont ouverts automatiquement après sa fermeture volontaire.

Le dialogue de réessai en cas d’échec de programmation d’un rappel reste à vérifier visuellement.

### Validation de l’association des checklists aux événements

Le 4 décembre 2026, l’utilisateur a confirmé la conservation des données après la migration Room 5 → 6, puis après redémarrage et exécution des tests instrumentés isolés. Il a validé l’association de checklists existantes, l’accès direct aux tâches depuis les détails d’un événement, l’actualisation de la progression de 33 % à 67 %, l’association de plusieurs checklists, leur dissociation manuelle et la conservation des checklists et de leurs tâches après suppression de l’événement associé.

Les rapports Gradle du 4 décembre indiquent **42 tests unitaires** et **6 tests instrumentés isolés** réussis, avec zéro échec et zéro test ignoré. Le rapport instrumenté inclut le test de migration 5 → 6.

## Finition des formulaires et restauration de l’état

En portrait, les formulaires d’événement, de profil, de checklist et de tâche conservent leur dialogue avec des champs défilants et des boutons fixes. En paysage, ils occupent tout l’écran. Le titre, les champs et les boutons défilent ensemble dans l’espace disponible au-dessus du clavier. Le sélecteur de date peut aussi défiler lorsque la hauteur disponible est réduite.

Android peut restaurer les brouillons de création et de modification, les filtres de profils et de catégorie, ainsi que l’ouverture différée d’un rappel après recréation du processus. Cette restauration repose sur l’état sauvegardé de l’activité et de la navigation. Les brouillons restent temporaires. Après une fermeture forcée ou un retrait de la tâche des applications récentes, leur récupération n’est pas garantie.

La compilation debug et les **45 tests unitaires** ont réussi après la correction du formulaire en paysage. Le test manuel avait confirmé le bon fonctionnement du portrait avant la correction. Le rendu avec le clavier ouvert dans les deux orientations et la restauration après une interruption réelle du processus restent à vérifier sur appareil.

L’icône adaptative DayTogether représente un calendrier avec un cœur et comporte une variante monochrome pour les lanceurs compatibles.
