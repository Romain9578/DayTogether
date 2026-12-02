# DayTogether

DayTogether est une application Android d’agenda familial réalisée dans le cadre d’un projet universitaire. Elle vise à réunir le planning et les listes de tâches de la famille dans une même application.

## Fonctionnalités prévues

- Création et gestion des événements dans un calendrier mensuel.
- Filtres pour choisir les événements affichés, notamment par profil.
- Checklists pour suivre les tâches à effectuer.
- Notifications de rappel.

## État du projet

Le module Android `:app` propose quatre onglets Compose et Material 3. Le calendrier permet de parcourir les mois et de sélectionner un jour. L’onglet Profils permet de créer un profil, de choisir parmi huit couleurs pastel, de modifier le nom et la couleur, puis de supprimer le profil après confirmation. Chaque carte affiche les initiales et la couleur du profil. Les noms vides sont refusés et la saisie est limitée à 30 caractères. Les profils sont enregistrés localement dans Room et restent disponibles après fermeture de l’application.

La gestion des profils a été validée manuellement par l’utilisateur sur l’émulateur Android. Les essais ont confirmé la création, le choix des couleurs, l’affichage des initiales, la modification du nom et de la couleur, la suppression, le blocage des noms vides et la conservation des profils après arrêt et relance. Les résultats détaillés figurent dans [AI_LOG.md](AI_LOG.md).

L’application prend en charge Android 8.0 (API 26) et versions ultérieures. Le projet configure les SDK de compilation et cible sur l’API 37.

L’interface suit le thème clair ou sombre du système. Les chaînes françaises par défaut se trouvent dans `res/values/strings.xml` et les traductions anglaises dans `res/values-en/strings.xml`. Le ViewModel de l’écran Profils expose un `StateFlow` et passe par le repository pour accéder à Room. Le schéma initial de la base se trouve dans `app/schemas/`.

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

Pour lancer le test de persistance Room sur un appareil ou un émulateur connecté :

```powershell
.\gradlew.bat connectedDebugAndroidTest
```
